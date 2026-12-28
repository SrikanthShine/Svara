import { create } from "zustand";

export const useAppStore = create((set) => ({
  apiStatus: "checking",
  setApiStatus: (apiStatus) => set({ apiStatus }),
}));

