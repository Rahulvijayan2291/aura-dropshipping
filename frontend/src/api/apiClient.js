import axios from 'axios';

const apiClient = axios.create({
  baseURL: 'http://localhost:8080', // Connects to your Spring Boot backend
  headers: {
    'Content-Type': 'application/json',
  },
});

// Auto-inject JWT token for your Java Full Stack requests
apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export default apiClient;