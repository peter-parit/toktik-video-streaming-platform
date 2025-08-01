// Utilities
import { defineStore } from 'pinia';
import axios from 'axios';
import { jwtDecode } from 'jwt-decode';

export const useAuthStore = defineStore('auth', {
  state: () => ({
    loggedIn: false as boolean,
    username: null as string | null,
    token: null as string | null,
    userId: null as number | null,
    ready: false,
  }),
  getters: {
    isLoggedIn: state => state.loggedIn,
    getUsername: state => state.username,
    getToken: state => state.token,
    getUserId: state => state.userId,
  },
  actions: {
    async login (token: string, username: string, userId: number) {

      this.loggedIn = true;
      this.username = username;
      this.token = token;
      this.userId = userId;
      this.ready = true;

      localStorage.setItem('jwtToken', token);
      localStorage.setItem('username', username);
      localStorage.setItem('userId', userId.toString());

      axios.defaults.headers.common['Authorization'] = `Bearer ${token}`;
    },

    async logout () {

      this.loggedIn = false;
      this.username = null;
      this.token = null;
      this.ready = true;

      localStorage.removeItem('jwtToken');
      localStorage.removeItem('username');
      localStorage.removeItem('userId');

      delete axios.defaults.headers.common['Authorization'];
    },

    async initializeAuth () {
      const token = localStorage.getItem('jwtToken');
      const username = localStorage.getItem('username');
      const userId = localStorage.getItem('userId');

      if (token && username && userId) {
        try {
          const decoded: { exp: number } = jwtDecode(token);
          const now = Date.now() / 1000;
          console.log(decoded.exp);
          console.log('time now', now);
          if (decoded.exp < now) {
            console.log('Expired expiration');
            await this.logout();
            return
          }
          this.token = token;
          this.username = username;
          this.userId = Number(userId);
          this.loggedIn = true;
          axios.defaults.headers.common['Authorization'] = `Bearer ${token}`;
        } catch (error) {
          console.error('Invalid token', error);
          await this.logout();
        }
      }

      this.ready = true;
    },
  },
});
