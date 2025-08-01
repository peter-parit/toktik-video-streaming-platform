from flask import Flask, request, jsonify
from converter import convert_video
from chunker import chunk_video
from thumbnailExtractor import extract_thumbnail
from celery import chain
from dotenv import load_dotenv
from workerUtils import logger

load_dotenv()

app = Flask(__name__)

@app.route('/process-video', methods=['POST'])
def process_video():
    data = request.get_json()
    video_key = data.get('video_key')
    videoId = data.get('videoId')

    if not video_key:
        return jsonify({"error": "video_key is required"}), 400

    logger.info(f"Starting tasks for {video_key}")
    task_chain = chain(
        convert_video.s(video_key, videoId),
        chunk_video.s(),
        extract_thumbnail.s()
    )
    result = task_chain.apply_async()

    return jsonify({"task_id": result.id, "status": "Task submitted"}), 202

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000)