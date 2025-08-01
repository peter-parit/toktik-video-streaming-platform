import axios from 'axios';

axios.interceptors.request.use(
  config => {
    const token = localStorage.getItem('jwtToken');
    if (config.url) {
      if (token && !config.url.includes('r2.cloudflarestorage.com')) {
        config.headers.Authorization = `Bearer ${token}`;
      } else {
        delete axios.defaults.headers.common['Authorization'];
      }
    }
    return config;
  },
  error => Promise.reject(error)
);
