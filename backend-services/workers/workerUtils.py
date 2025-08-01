import boto3
from botocore.config import Config
import os
import shutil
import redis
from dotenv import load_dotenv
import logging
import uuid

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

load_dotenv()

def get_task_tmp_dir(task_id):
    return f"/tmp/chunks/{task_id}_{uuid.uuid4().hex}"

def setup_task_paths(task_id=None):
    task_id = task_id or str(uuid.uuid4())
    TMP_DIR = get_task_tmp_dir(task_id)
    INPUT_MP4 = os.path.join(TMP_DIR, "input.mp4")
    CONVERTED_MP4 = os.path.join(TMP_DIR, "converted.mp4")
    return TMP_DIR, INPUT_MP4, CONVERTED_MP4

BUCKET = os.getenv("BUCKET_NAME")

s3_config = Config(
    retries={'max_attempts': 5, 'mode': 'adaptive'},
    max_pool_connections=50,
    signature_version='s3v4',
    tcp_keepalive=True,
    connect_timeout=10,
    read_timeout=60
)

s3 = boto3.client(
    service_name="s3",
    endpoint_url=os.getenv("R2_ENDPOINT"),
    aws_access_key_id=os.getenv("R2_ACCESS_KEY_ID"),
    aws_secret_access_key=os.getenv("R2_SECRET_ACCESS_KEY"),
    region_name="auto",
    config=s3_config,
)

redis_client = redis.Redis(
    host=os.getenv('REDIS_HOST', 'redis'),
    port=int(os.getenv('REDIS_PORT', 6379)),
    db=0,
    decode_responses=True
)

def cleanup(tmp_dir):
    try:
        if os.path.exists(tmp_dir):
            shutil.rmtree(tmp_dir)
    except Exception as e:
        logger.error(f"Error deleting {tmp_dir}: {e}")