import axios from 'axios';

// The frontend talks ONLY to the API Gateway.
export const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8090';

const api = axios.create({ baseURL: API_URL });

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (res) => res,
  (err) => {
    const status = err.response?.status;
    if (status === 401 && !window.location.pathname.startsWith('/login')) {
      // not logged in or token expired: back to the login page
      localStorage.removeItem('token');
      window.location.href = '/login';
    }
    // 403 is handled by the pages: they show an "Access denied" message
    err.friendly = friendlyMessage(err);
    err.portalError = { serverMessage: err.friendly, status };
    return Promise.reject(err);
  }
);

export function friendlyMessage(err) {
  const d = err.response?.data;
  if (!err.response) return 'Cannot reach the server';
  if (d?.errors && Object.keys(d.errors).length) {
    return `${d.message}: ` + Object.entries(d.errors).map(([k, v]) => `${k} ${v}`).join(', ');
  }
  if (err.response.status === 403) return d?.message || 'Access denied';
  return d?.message || `Request failed (${err.response.status})`;
}

export default api;
