import { apiClient } from "../../shared/api/client.js";
import { useAuthStore } from "./authStore.js";

let restoreRequest;

function responseData(response) {
  return response.data.data;
}

export async function login(credentials) {
  const session = responseData(await apiClient.post("/auth/login", credentials));
  useAuthStore.getState().setSession(session);
  return session.user;
}

export async function register(details) {
  const session = responseData(await apiClient.post("/auth/register", details));
  useAuthStore.getState().setSession(session);
  return session.user;
}

export async function restoreAuthSession() {
  const store = useAuthStore.getState();
  if (store.initialized) return;
  if (restoreRequest) return restoreRequest;

  restoreRequest = (async () => {
    try {
      const session = responseData(await apiClient.post("/auth/refresh"));
      useAuthStore.getState().setSession(session);
    } catch (error) {
      if (error.response?.status === 401) {
        useAuthStore.getState().clearSession();
      } else {
        useAuthStore.getState().setSessionError(
          "Your session could not be restored. Please sign in again.",
        );
        useAuthStore.getState().markInitialized();
      }
    } finally {
      restoreRequest = undefined;
    }
  })();
  return restoreRequest;
}

export async function logout() {
  try {
    await apiClient.post("/auth/logout");
  } finally {
    useAuthStore.getState().clearSession();
  }
}

export function getApiErrorMessage(error, fallback) {
  return error.response?.data?.error?.message || fallback;
}
