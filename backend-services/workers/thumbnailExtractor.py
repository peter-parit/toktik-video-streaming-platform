import os
import subprocess
import json
from celeryConfig import app
from celery.exceptions import Retry
from workerUtils import s3, redis_client, BUCKET, setup_task_paths, cleanup, logger
from botocore.exceptions import ClientError

@app.task(queue='thumbnail', bind=True, default_retry_delay=30, max_retries=3)
def extract_thumbnail(self, data):
    TMP_DIR, INPUT_MP4, _ = setup_task_paths(self.request.id)
    
    FULL_KEY = data["full_key"]
    OBJECT_KEY = data["object_key"]
    m3u8_key = data["m3u8_key"]
    CONVERTED_KEY = data["converted_key"]
    thumbnail_path = f"{TMP_DIR}/{OBJECT_KEY}_thumbnail.jpg"
    REDIS_CHANNEL = "video_metadata"
    videoId = data["videoId"]
    PROGRESS_CHANNEL = f"video:progress:{videoId}"

    try:
        logger.info(f"Downloading video {CONVERTED_KEY} for thumbnail")
        os.makedirs(TMP_DIR, exist_ok=True)
        with open(INPUT_MP4, "wb") as f:
            s3.download_fileobj(Bucket=BUCKET, Key=CONVERTED_KEY, Fileobj=f)

        logger.info("Extracting thumbnail")
        
        progress = {
            "videoId": videoId,
            "progress": 85
        }
        
        redis_client.publish(PROGRESS_CHANNEL, json.dumps(progress))
        redis_client.set(PROGRESS_CHANNEL, progress["progress"])    
        
        subprocess.run([
            "ffmpeg",
            "-i", INPUT_MP4,
            "-ss", "1",
            "-vframes", "1",
            thumbnail_path
        ], check=True)

        thumbnail_key = f"thumbnail/{OBJECT_KEY}.jpg"
        logger.info(f"Uploading thumbnail to {thumbnail_key}")
        try:
            s3.upload_file(thumbnail_path, BUCKET, thumbnail_key)
        except ClientError as e:
            logger.warning(f"Task {self.request.id} retrying due to S3 error: {e}")
            raise self.retry(exc=e)

        # submit metadata to redis channel, where backend subscribes to
        metadata = {
            "objectKey": FULL_KEY, # send the full key because OBJECT_KEY was the extracted version only
            "convertedKey": CONVERTED_KEY,
            "m3u8Key": m3u8_key,
            "thumbnailKey": thumbnail_key,
            "status": "Published"
        }
        
        progress2 = {
            "videoId": videoId,
            "progress": 100 
        }
        redis_client.publish(PROGRESS_CHANNEL, json.dumps(progress2))
        redis_client.set(PROGRESS_CHANNEL, progress2["progress"])
        
        try:
            logger.info(f"Published metadata to Redis channel {REDIS_CHANNEL}: {metadata}")
            redis_client.publish(REDIS_CHANNEL, json.dumps(metadata))
        except Exception as e:
            logger.error(f"Failed to publish to Redis: {e}")
            raise

        cleanup(TMP_DIR)
        return {"objectKey": OBJECT_KEY, "convertedKey": CONVERTED_KEY, "m3u8Key": m3u8_key, "thumbnailKey": thumbnail_key, "status": "Published"}
    except subprocess.CalledProcessError as e:
        cleanup(TMP_DIR)
        raise Exception(f"FFmpeg thumbnail extraction failed: {e}")
    except ClientError as e:
        cleanup(TMP_DIR)
        logger.warning(f"Task {self.request.id} retrying due to S3 error: {e}")
        raise self.retry(exc=e)
    except Exception as e:
        cleanup(TMP_DIR)
        raise Exception(f"Error extracting thumbnail: {e}")