import os
import subprocess
import json
from celeryConfig import app
from celery.exceptions import Retry
from workerUtils import s3, BUCKET, setup_task_paths, cleanup, logger, redis_client
from botocore.exceptions import ClientError
from boto3.s3.transfer import TransferConfig
from concurrent.futures import ThreadPoolExecutor, as_completed

def upload_file_with_retry(file_info, max_retries=3):
    full_path, fname = file_info
    
    transfer_config = TransferConfig(
        max_concurrency=10,       # number of threads per file upload
        multipart_threshold=8*1024*1024,  # 8 MB multipart threshold
        multipart_chunksize=8*1024*1024,
        use_threads=True
    )
    
    for attempt in range(max_retries):
        try:
            s3.upload_file(full_path, BUCKET, f"chunks/{fname}", Config=transfer_config)
            logger.info(f"Successfully uploaded {fname}")
            return fname, True
        except ClientError as e:
            if attempt == max_retries - 1:
                logger.error(f"Failed to upload {fname} after {max_retries} attempts: {e}")
                return fname, False
            logger.warning(f"Upload attempt {attempt + 1} failed for {fname}: {e}")
    return fname, False

@app.task(queue='chunker', bind=True, default_retry_delay=30, max_retries=3)
def chunk_video(self, data):
    TMP_DIR, INPUT_MP4, _ = setup_task_paths(self.request.id)
    FULL_KEY = data["full_key"]
    OBJECT_KEY = data["object_key"]
    CONVERTED_KEY = data["converted_key"]
    videoId = data["videoId"]
    PROGRESS_CHANNEL = f"video:progress:{videoId}"

    output_playlist = f"{TMP_DIR}/{OBJECT_KEY}.m3u8"
    segment_pattern = f"{TMP_DIR}/{OBJECT_KEY}_%02d.ts"

    try:
        logger.info(f"Downloading converted video {CONVERTED_KEY} from R2")
        os.makedirs(TMP_DIR, exist_ok = True)
        
        progress = {
            "videoId": videoId,
            "progress": 40
        }
        
        # publish progress to Redis channel
        redis_client.publish(PROGRESS_CHANNEL, json.dumps(progress))
        redis_client.set(PROGRESS_CHANNEL, progress["progress"])
        
        s3.download_file(BUCKET, CONVERTED_KEY, INPUT_MP4)

        logger.info("Converting to HLS format")
        subprocess.run([
            "ffmpeg",
            "-i", INPUT_MP4,
            "-c:v", "copy",
            "-c:a", "copy",
            "-start_number", "0",
            "-hls_time", "8",   
            "-hls_list_size", "0",
            "-hls_flags", "independent_segments",
            "-threads", "0", 
            "-hls_segment_filename", segment_pattern,
            "-f", "hls",
            output_playlist
        ], check=True)
        
        progress1 = {
            "videoId": videoId,
            "progress": 60
        }
        
        redis_client.publish(PROGRESS_CHANNEL, json.dumps(progress1))
        redis_client.set(PROGRESS_CHANNEL, progress1["progress"])

        logger.info(f"Task {self.request.id} uploading HLS chunks in parallel")
        
        # parallel upload
        files_to_upload = []
        for fname in os.listdir(TMP_DIR):
            full_path = os.path.join(TMP_DIR, fname)
            if os.path.isfile(full_path):
                files_to_upload.append((full_path, fname))
        
        failed_uploads = []
        with ThreadPoolExecutor(max_workers=8) as executor:
            future_to_file = {
                executor.submit(upload_file_with_retry, file_info): file_info[1] 
                for file_info in files_to_upload
            }
            
            for future in as_completed(future_to_file):
                fname = future_to_file[future]
                try:
                    result_fname, success = future.result()
                    if not success:
                        failed_uploads.append(result_fname)
                except Exception as e:
                    logger.error(f"Upload thread failed for {fname}: {e}")
                    failed_uploads.append(fname)
        

        # fallback for failed uploads
        if failed_uploads:
            logger.warning(f"Retrying {len(failed_uploads)} failed uploads")
            for fname in failed_uploads:
                full_path = os.path.join(TMP_DIR, fname)
                try:
                    s3.upload_file(full_path, BUCKET, f"chunks/{fname}")
                    logger.info(f"Successfully retried upload of {fname}")
                except ClientError as e:
                    logger.error(f"Final retry failed for {fname}: {e}")
                    cleanup(TMP_DIR)
                    raise self.retry(exc=e)

        m3u8Key = f"chunks/{OBJECT_KEY}.m3u8"
        
        progress2 = {
            "videoId": videoId,
            "progress": 70
        }
        
        redis_client.publish(PROGRESS_CHANNEL, json.dumps(progress2))
        redis_client.set(PROGRESS_CHANNEL, progress2["progress"])

        cleanup(TMP_DIR)

        print("Processed Successfully")
        return {"full_key": FULL_KEY, "object_key": OBJECT_KEY, "m3u8_key": m3u8Key, "converted_key": CONVERTED_KEY, "videoId": videoId}
    
    except subprocess.CalledProcessError as e:
        cleanup(TMP_DIR)
        raise Exception(f"FFmpeg chunking failed: {e}")
    except ClientError as e:
        cleanup(TMP_DIR)
        logger.warning(f"Task {self.request.id} retrying due to S3 error: {e}")
        raise self.retry(exc=e)
    except Exception as e:
        cleanup(TMP_DIR)
        raise Exception(f"Error chunking video: {e}")