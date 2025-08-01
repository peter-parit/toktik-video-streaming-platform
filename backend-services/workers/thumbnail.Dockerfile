FROM python:3.13-slim

RUN apt-get update && apt-get install -y ffmpeg && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir --upgrade -r requirements.txt

COPY celeryConfig.py .
COPY workerUtils.py .
COPY chunker.py .
COPY converter.py .
COPY thumbnailExtractor.py .

CMD ["celery", "-A", "celeryConfig", "worker", "--loglevel=info", "-Q", "thumbnail", "-n", "thumbnail@%h"]
