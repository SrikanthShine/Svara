import axios from "axios";
import { useAuthStore } from "../../modules/auth/authStore.js";

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "/api/v1",
  timeout: 10000,
  withCredentials: true,
  headers: {
    Accept: "application/json",
  },
});

apiClient.interceptors.request.use((config) => {
  const token = useAuthStore.getState().accessToken;
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  } else {
    delete config.headers.Authorization;
  }
  return config;
});

let refreshRequest;

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const request = error.config;
    const isAuthEndpoint = request?.url?.startsWith("/auth/");
    if (
      error.response?.status !== 401 ||
      !request ||
      request._retry ||
      isAuthEndpoint ||
      !useAuthStore.getState().accessToken
    ) {
      return Promise.reject(error);
    }

    request._retry = true;
    if (!refreshRequest) {
      refreshRequest = apiClient
        .post("/auth/refresh")
        .then((response) => {
          const session = response.data.data;
          useAuthStore.getState().setSession(session);
          return session.accessToken;
        })
        .catch((refreshError) => {
          useAuthStore.getState().clearSession();
          return Promise.reject(refreshError);
        })
        .finally(() => {
          refreshRequest = undefined;
        });
    }

    try {
      const accessToken = await refreshRequest;
      request.headers.Authorization = `Bearer ${accessToken}`;
      return apiClient(request);
    } catch (refreshError) {
      return Promise.reject(refreshError);
    }
  },
);

