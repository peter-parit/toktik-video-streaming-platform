import { io, Socket } from 'socket.io-client';

let socket: Socket | null = null;

export function connectSocket (token: string): Socket {
  const isDev = window.location.port === '8000';
  const URL = isDev ? 'http://localhost:3000' : undefined;

  socket = io(URL, {
    path: '/socket.io/',
    transports: ['websocket'],
    withCredentials: true,
    auth: {
      token,
    },
  });
  return socket;
}

export function getSocket (): Socket {
  if (!socket) throw new Error('Socket not connected');
  return socket;
}
