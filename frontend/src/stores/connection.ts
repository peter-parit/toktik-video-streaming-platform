import { defineStore } from 'pinia';
import { connectSocket, getSocket } from '@/socket';

// To be used in any pages that requires websocket connection
export const useConnectionStore = defineStore('connection', {
  state: () => ({
    isConnected: false,
  }),

  actions: {
    bindEvents () {
      const socket = getSocket();

      socket.off('connect');
      socket.off('disconnect');

      socket.on('connect', () => {
        this.isConnected = true;
      });

      socket.on('disconnect', () => {
        this.isConnected = false;
      });
    },

    connect (token: string) {
      console.log('connect');
      connectSocket(token);
      this.bindEvents();
    },

    getSocketInstance () {
      return getSocket();
    },
  },
});
