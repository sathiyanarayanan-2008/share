import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';

// Dynamically use cloud production backend URL if configured (e.g. on Vercel/Render),
// or default to relative '/api' which Vite proxies locally
const env = (import.meta as any).env || {};
const rawEnvUrl: string = (env.VITE_API_URL || env.VITE_API_BASE_URL || '/api').trim();

export const normalizeBaseUrl = (url: string): string => {
  if (url === '/api' || url.startsWith('/')) {
    return url.endsWith('/api') ? url : `${url.replace(/\/+$/, '')}/api`;
  }
  const withProtocol = /^https?:\/\//i.test(url) ? url : `https://${url}`;
  const trimmed = withProtocol.replace(/\/+$/, '');
  return trimmed.endsWith('/api') ? trimmed : `${trimmed}/api`;
};

const baseURL = normalizeBaseUrl(rawEnvUrl);

export interface ServerWakeStatus {
  waking: boolean;
  retryAttempt: number;
}

type StatusListener = (status: ServerWakeStatus) => void;

const statusListeners = new Set<StatusListener>();
let currentStatus: ServerWakeStatus = { waking: false, retryAttempt: 0 };
let inFlightCount = 0;
let slowTimer: ReturnType<typeof setTimeout> | null = null;

const emitStatus = (next: ServerWakeStatus) => {
  if (currentStatus.waking === next.waking && currentStatus.retryAttempt === next.retryAttempt) {
    return;
  }
  currentStatus = next;
  statusListeners.forEach((cb) => cb(currentStatus));
};

export const subscribeServerStatus = (listener: StatusListener): (() => void) => {
  statusListeners.add(listener);
  listener(currentStatus);
  return () => {
    statusListeners.delete(listener);
  };
};

const markRequestStart = () => {
  inFlightCount++;
  if (!slowTimer && !currentStatus.waking) {
    slowTimer = setTimeout(() => {
      slowTimer = null;
      if (inFlightCount > 0) {
        emitStatus({ waking: true, retryAttempt: currentStatus.retryAttempt });
      }
    }, 3500);
  }
};

const markRequestEnd = (resetWaking: boolean) => {
  inFlightCount = Math.max(0, inFlightCount - 1);
  if (inFlightCount === 0 && slowTimer) {
    clearTimeout(slowTimer);
    slowTimer = null;
  }
  if (resetWaking || inFlightCount === 0) {
    emitStatus({ waking: false, retryAttempt: 0 });
  }
};

interface RetryableConfig extends InternalAxiosRequestConfig {
  _retryCount?: number;
}

export const isColdStartRetryable = (error: Partial<AxiosError>): boolean => {
  const config = error.config;
  if (!config) return false;
  const method = (config.method || 'get').toLowerCase();
  const url = config.url || '';
  const isSafeToRetry = method === 'get' || method === 'head' || url.includes('/auth/');
  if (!isSafeToRetry) return false;

  const status = error.response?.status;
  if (!status) {
    // Network / CORS-on-502 / timeout before backend finished booting
    return true;
  }
  return status === 502 || status === 503 || status === 504;
};

const api = axios.create({
  baseURL,
  timeout: 25000,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Request interceptor to attach JWT token and monitor slow cold-start requests
api.interceptors.request.use((config) => {
  markRequestStart();
  const token = localStorage.getItem('sharebite_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Response interceptor: auto-retry cold starts cleanly and handle 401 unauthorized
api.interceptors.response.use(
  (response) => {
    markRequestEnd(true);
    return response;
  },
  async (error: AxiosError) => {
    const config = error.config as RetryableConfig | undefined;
    const retryCount = config?._retryCount ?? 0;

    if (config && isColdStartRetryable(error) && retryCount < 4) {
      markRequestEnd(false);
      const nextAttempt = retryCount + 1;
      config._retryCount = nextAttempt;
      emitStatus({ waking: true, retryAttempt: nextAttempt });
      const delayMs = Math.min(2500 * nextAttempt, 8000);
      await new Promise((resolve) => setTimeout(resolve, delayMs));
      return api(config);
    }

    markRequestEnd(false);

    if (error.response?.status === 401 && typeof window !== 'undefined') {
      const currentPath = window.location.pathname;
      if (!currentPath.includes('/login') && !currentPath.includes('/register') && currentPath !== '/') {
        localStorage.removeItem('sharebite_token');
        localStorage.removeItem('sharebite_user');
      }
    }
    return Promise.reject(error);
  }
);

export const warmupBackend = () => {
  api.get('/health').catch(() => {
    // Silent background warmup ping for Render free-tier instances
  });
};

export default api;
