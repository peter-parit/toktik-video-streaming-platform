import axios from 'axios';

const axiosR2 = axios.create({
  baseURL: 'https://2dec8ea67a05b9aa35a9b30e0fd4f550.r2.cloudflarestorage.com',
  withCredentials: false,
  headers: {
    common: {
      Authorization: undefined, // Explicitly remove Authorization header
    },
  },
});

export default axiosR2;
