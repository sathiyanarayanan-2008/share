import axios from 'axios';

// Dynamically use cloud production backend URL if configured (e.g. on Vercel/Render),
// or default to relative '/api' which Vite proxies locally
const env = (import.meta as any).env || {};
const rawEnvUrl: string = (env.VITE_API_URL || env.VITE_API_BASE_URL || '/api').trim();

const normalizeBaseUrl = (url: string): string => {
  if (url === '/api' || url.startsWith('/')) {
    return url.endsWith('/api') ? url : `${url.replace(/\/+$/, '')}/api`;
  }
  const withProtocol = /^https?:\/\//i.test(url) ? url : `https://${url}`;
  const trimmed = withProtocol.replace(/\/+$/, '');
  return trimmed.endsWith('/api') ? trimmed : `${trimmed}/api`;
};

const baseURL = normalizeBaseUrl(rawEnvUrl);

const api = axios.create({
  baseURL,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Request interceptor to attach JWT token
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('sharebite_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Response interceptor to handle 401 unauthorized
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      // If token expired, clear and optionally redirect
      const currentPath = window.location.pathname;
      if (!currentPath.includes('/login') && !currentPath.includes('/register') && currentPath !== '/') {
        localStorage.removeItem('sharebite_token');
        localStorage.removeItem('sharebite_user');
      }
    }
    return Promise.reject(error);
  }
);

export default api;
