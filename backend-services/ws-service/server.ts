import express from 'express';
import http from 'http';
import {Server} from 'socket.io';
import dotenv from 'dotenv';
import {createClient} from "redis";
import {createAdapter} from "@socket.io/redis-adapter";
import jwt from 'jsonwebtoken';
import buffer from "buffer";

interface NotificationBody {
    videoId: number;
    notificationType: string;
    notificationId: string;
    value: number;
    comment: string;
    username: string;
    uploadTime: string | '';
    author?: string;
    message: string;
    subscriber?: string;
}

dotenv.config();

async function main() {
    const REDIS_SERVER = process.env.REDIS_SERVER;

    const pubClient = createClient({url: REDIS_SERVER});
    const subClient = pubClient.duplicate();

    await Promise.all([
        pubClient.connect(),
        subClient.connect()
    ]);

    pubClient.on('error', (err) => {
        console.error('Redis pubClient error:', err);
    });

    subClient.on('error', (err) => {
        console.error('Redis subClient error:', err);
    });

    const app = express();
    const server = http.createServer(app);
    let joinedRoom = false;
    const io = new Server(server, {
        cors: {
            origin: ['http://localhost:8000', 'http://localhost'],
            credentials: true,
            methods: ['GET', 'POST'],
        },
        adapter: createAdapter(pubClient, subClient),
    });

    io.use((socket, next) => {
        const token = socket.handshake.auth.token;

        if (!token) {
            console.log('Socket connection rejected: no token');
            return next(new Error("No token"));
        }

        try {
            const base64_key = process.env.JWT_SECRET_KEY;
            if (!base64_key) {
                throw new Error('JWT key is required');
            }

            // decode base64
            const jwt_key = Buffer.from(base64_key, 'base64');
            (socket as any).user = jwt.verify(token, jwt_key, { algorithms: ['HS384'] });

            next();
        } catch (err) {
            console.error('Something went wrong: ' + (err as Error).message);
            return next(new Error("Unauthorized"));
        }
    });

    io.on('connection', (socket) => {
        console.log('client connected:', socket.id);
        joinedRoom = false; // refreshing and such

        // room for user's navbar notifications
        socket.on('join-room', (roomId) => {
            if (!joinedRoom) {
                socket.join(roomId);
                console.log(`client ${socket.id} joined room: ${roomId}`);

                joinedRoom = true;
            }
        })
    });

    await subClient.subscribe('notifications', async (message) => {
        const notification: NotificationBody = JSON.parse(message);
        const { videoId,
            value,
            comment,
            username,
            uploadTime,
            author,
            notificationId,
            notificationType,
            subscriber} = notification;

        const isNew = await pubClient.set(
            notificationId,
            '1',
            {condition: 'NX', EX: 30}
        )
        if (isNew) {
            console.log('New message sent: ' + notificationId);
            switch (notificationType) {
                case 'view':
                    io.emit('updateView', { count: value });
                    io.emit('updateViewAll', {videoId, count: value})

                    if (author) {
                        console.log(`Sending view notif to ${author}`)
                        io.to(`user:${author}`).emit('new-notification');
                    }
                    break;
                case 'like':
                    io.emit('updateLike', {likes: value});
                    io.emit('updateLikeAll', {videoId, likes: value});

                    if (author) {
                        io.to(`user:${author}`).emit('new-notification')
                    }
                    break;
                case 'comment':
                    io.emit('addComment', {author: username, comment, uploadTime});

                    if (author) {
                        io.to(`user:${author}`).emit('new-notification')
                    }

                    if (subscriber && author !== subscriber) {
                        io.to(`user:${subscriber}`).emit('new-notification')
                    }
                    break;
                case 'view_update':
                    io.emit('updateViewBatch', { count: value });
                    io.emit('updateViewAll', {videoId, count: value})
                    break;
            }
        }
    });
    console.log('Client Subscribed');

    server.listen(3000, () => {
        console.log('Socket.IO server on http://localhost:3000');
    });

    await subClient.pSubscribe('video:progress:*', (message, channel) => {
        try {
            const data = JSON.parse(message);
            const videoId = data.videoId;
            const progress = data.progress;

            console.log(`Progress update for video ${videoId}: ${progress}%`);

            io.emit('video-progress', { videoId, progress });

        } catch (err) {
            console.error('Invalid progress message:', err);
        }
    });

    await subClient.subscribe('new-video', (message) => {
        try {
            const video = JSON.parse(message);
            console.log('Broadcasting new video:', video);
            io.emit('new-video-all', video);
        } catch (err) {
            console.error('Invalid new video message:', err);
        }
    });

}

main().catch(err => {
    console.error('Failed to start server:', err);
});