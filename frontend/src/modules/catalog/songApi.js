import { apiClient } from "../../shared/api/client.js";

export async function fetchSongs({ search = "", page = 0, size = 20 } = {}) {
  const response = await apiClient.get("/songs", {
    params: { q: search || undefined, page, size },
  });
  return response.data.data;
}

export function getStreamUrl(song) {
  const apiBase = new URL(apiClient.defaults.baseURL || "/api/v1", window.location.origin);
  return new URL(song.streamUrl, apiBase.origin).toString();
}
