# toktik-video-streaming-platform
Streaming platform with features from YouTube and TikTok as part of my project in my Scalable Systems class in MUIC. I get to have some hands on learning on how to use docker-compose for testing and developing, then deploy it fully on kubernetes, with the help of CI/CD ideas. Final outcome was to ensure a scalable deployment through multi-nodes.

I also learned how to stream videos in HLS format using ffmpeg, which was done through Celery workers in Python. These files is then saved through to an S3 Storage. Additionally, JWT is also used for authentication and authorization, and Redis is used as a Pub-Sub with the backend and with websockets.

Overall, I've learned various new topics on developing a web app, with the focus of security, scalability, integrity, and consistency. It taught me ways to structure my codes and work files into services, which decouples them.
