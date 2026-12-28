import { create } from "zustand";

export const usePlayerStore = create((set, get) => ({
  queue: [],
  currentIndex: -1,
  currentSong: null,
  isPlaying: false,
  currentTime: 0,
  duration: 0,
  volume: 0.8,
  error: null,
  playSong: (song, songs = []) => {
    const queue = songs.length ? songs : [song];
    let currentIndex = queue.findIndex((item) => item.id === song.id);
    if (currentIndex < 0) {
      queue.unshift(song);
      currentIndex = 0;
    }
    set({
      queue,
      currentIndex,
      currentSong: song,
      isPlaying: true,
      currentTime: 0,
      duration: 0,
      error: null,
    });
  },
  togglePlayback: () =>
    set((state) => ({
      isPlaying: state.currentSong ? !state.isPlaying : false,
      error: null,
    })),
  setPlaying: (isPlaying) => set({ isPlaying }),
  setCurrentTime: (currentTime) => set({ currentTime }),
  setDuration: (duration) => set({ duration }),
  setVolume: (volume) => set({ volume }),
  setError: (error) => set({ error }),
  previousTrack: () => {
    const { queue, currentIndex, currentTime, currentSong } = get();
    if (!currentSong) return;
    if (currentTime > 3) {
      set({ currentTime: 0 });
      return;
    }
    const index = Math.max(0, currentIndex - 1);
    set({ currentIndex: index, currentSong: queue[index], currentTime: 0, error: null });
  },
  nextTrack: () => {
    const { queue, currentIndex, currentSong } = get();
    if (!currentSong) return;
    if (currentIndex + 1 >= queue.length) {
      set({ isPlaying: false, currentTime: 0 });
      return;
    }
    const index = currentIndex + 1;
    set({ currentIndex: index, currentSong: queue[index], currentTime: 0, error: null });
  },
}));
