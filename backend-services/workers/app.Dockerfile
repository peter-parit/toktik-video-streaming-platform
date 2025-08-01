FROM python:3.13-slim

RUN apt-get update && apt-get install -y ffmpeg && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir --upgrade -r requirements.txt

COPY app.py .
COPY celeryConfig.py .
COPY workerUtils.py .
COPY converter.py .
COPY chunker.py .
COPY thumbnailExtractor.py .

EXPOSE 5000

CMD ["python", "app.py"]
