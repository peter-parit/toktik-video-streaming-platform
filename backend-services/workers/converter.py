import os
import subprocess
import json
from celeryConfig import app
from celery.exceptions import Retry
from workerUtils import s3, BUCKET, setup_task_paths, cleanup, logger, redis_client
from botocore.exceptions import ClientError
from boto3.s3.transfer import TransferConfig

@app.task(queue='converter', bind=True, default_retry_delay=30, max_retries=3)
def convert_video(self, full_key, videoId):
    TMP_DIR, INPUT_MP4, CONVERTED_MP4 = setup_task_paths(self.request.id)
    FULL_KEY = full_key
    OBJECT_KEY = os.path.basename(FULL_KEY).replace(".mp4", "")
    CONVERTED_KEY = f"converted/{OBJECT_KEY}.mp4"
    PROGRESS_CHANNEL = f"video:progress:{videoId}"

    try:
        logger.info("Downloading the video from s3 bucket.")
        os.makedirs(TMP_DIR, exist_ok=True)
        
        progress = {
            "videoId": videoId,
            "progress": 15
        }
        
        # publish progress to Redis channel
        redis_client.publish(PROGRESS_CHANNEL, json.dumps(progress))
        redis_client.set(PROGRESS_CHANNEL, progress["progress"])
        
        s3.download_file(BUCKET, FULL_KEY, INPUT_MP4)

        logger.info("Converting video to H.264/AAC")
        
        progress2 = {
            "videoId": videoId,
            "progress": 30
        }
        
        # publish progress to Redis channel
        redis_client.publish(PROGRESS_CHANNEL, json.dumps(progress2))
        redis_client.set(PROGRESS_CHANNEL, progress2["progress"])
        
        subprocess.run([
            "ffmpeg",
            "-i", INPUT_MP4,
            "-c:v", "libx264",
            "-preset", "medium",
            "-crf", "23",    
            "-c:a", "aac",
            "-movflags", "+faststart",
            "-threads", "0",
            "-y",
            CONVERTED_MP4
        ], check=True)

        logger.info(f"Task {self.request.id} uploading converted video to {CONVERTED_KEY}")
        try:
            transfer_config = TransferConfig(
                max_concurrency=10,     
                multipart_threshold=8 * 1024 * 1024,  # 8 MB multipart threshold
                multipart_chunksize=8 * 1024 * 1024,  # 8 MB chunk size
                use_threads=True
            )
            s3.upload_file(CONVERTED_MP4, BUCKET, CONVERTED_KEY, Config=transfer_config)
        except ClientError as e:
            logger.warning(f"Task {self.request.id} retrying due to S3 error: {e}")
            raise self.retry(exc=e)
        
        cleanup(TMP_DIR)
        return {"full_key": FULL_KEY, "object_key": OBJECT_KEY, "converted_key": CONVERTED_KEY, "videoId": videoId}
    except s3.exceptions.NoSuchKey:
        cleanup(TMP_DIR)
        raise Exception(f"File {FULL_KEY} not found in bucket {BUCKET}")
    except subprocess.CalledProcessError as e:
        cleanup(TMP_DIR)
        raise Exception(f"FFmpeg conversion failed: {e}")
    except ClientError as e:
        cleanup(TMP_DIR)
        logger.warning(f"Task {self.request.id} retrying due to S3 error: {e}")
        raise self.retry(exc=e)
    except Exception as e:
        cleanup(TMP_DIR)
        raise Exception(f"Error converting video: {e}")