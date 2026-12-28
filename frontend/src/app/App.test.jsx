import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { BrowserRouter } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import App from "./App.jsx";
import { apiClient } from "../shared/api/client.js";
import { useAuthStore } from "../modules/auth/authStore.js";

vi.mock("../shared/api/client.js", () => ({
  apiClient: {
    get: vi.fn(),
    post: vi.fn(),
  },
}));

describe("Svara application shell", () => {
  beforeEach(() => {
    window.history.replaceState({}, "", "/");
    useAuthStore.setState({
      accessToken: null,
      user: null,
      initialized: false,
      sessionError: null,
    });
    apiClient.get.mockImplementation((path) => Promise.resolve({
      data: {
        success: true,
        data: path === "/songs"
          ? { items: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }
          : { status: "UP" },
      },
    }));
    apiClient.post.mockRejectedValue({ response: { status: 401 } });
  });

  it("renders navigation, home content, player, and backend status", async () => {
    render(
      <BrowserRouter>
        <App />
      </BrowserRouter>,
    );

    expect(screen.getByRole("navigation", { name: "Main navigation" })).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { name: /a home for music/i }),
    ).toBeInTheDocument();
    expect(screen.getByText("Nothing playing")).toBeInTheDocument();
    expect(await screen.findByText("API connected")).toBeInTheDocument();
    expect(apiClient.get).toHaveBeenCalledWith("/health");
  });

  it("registers through the API and stores the in-memory session", async () => {
    const user = userEvent.setup();
    const profile = {
      id: "user-1",
      username: "listener",
      email: "listener@example.com",
      role: "USER",
      preferences: {
        preferredGenres: [],
        preferredLanguages: [],
        dailyListeningLimitSeconds: null,
        remindersEnabled: false,
      },
    };
    apiClient.post.mockImplementation((path) => {
      if (path === "/auth/register") {
        return Promise.resolve({
          data: { data: { accessToken: "access-token", user: profile } },
        });
      }
      return Promise.reject({ response: { status: 401 } });
    });

    render(
      <BrowserRouter>
        <App />
      </BrowserRouter>,
    );
    await user.click(screen.getAllByRole("link", { name: "Join free" })[0]);
    await user.type(screen.getByLabelText("Username"), "listener");
    await user.type(screen.getByLabelText("Email"), "listener@example.com");
    await user.type(screen.getByLabelText("Password", { selector: "input" }), "correct horse battery");
    await user.type(screen.getByLabelText("Confirm password"), "correct horse battery");
    await user.click(screen.getByRole("button", { name: "Create account" }));

    expect(apiClient.post).toHaveBeenCalledWith("/auth/register", {
      username: "listener",
      displayName: null,
      email: "listener@example.com",
      password: "correct horse battery",
      preferredGenres: [],
      preferredLanguages: [],
    });
    expect(useAuthStore.getState().accessToken).toBe("access-token");
    expect(useAuthStore.getState().user).toEqual(profile);
  });

  it("redirects unauthenticated users from the profile to sign in", async () => {
    window.history.pushState({}, "", "/profile");
    render(
      <BrowserRouter>
        <App />
      </BrowserRouter>,
    );

    expect(await screen.findByRole("heading", { name: "Sign in to Svara" })).toBeInTheDocument();
  });
});

