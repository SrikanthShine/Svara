import { create } from "zustand";

export const useAuthStore = create((set) => ({
  accessToken: null,
  user: null,
  initialized: false,
  sessionError: null,
  setSession: ({ accessToken, user }) =>
    set({ accessToken, user, initialized: true, sessionError: null }),
  setUser: (user) => set({ user }),
  clearSession: () =>
    set({ accessToken: null, user: null, initialized: true, sessionError: null }),
  setSessionError: (sessionError) => set({ sessionError }),
  markInitialized: () => set({ initialized: true }),
}));
