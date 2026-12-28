import { useEffect } from "react";
import { Route, Routes } from "react-router-dom";
import AppShell from "./AppShell.jsx";
import HomePage from "../modules/home/HomePage.jsx";
import PlaceholderPage from "../modules/home/PlaceholderPage.jsx";
import ForgotPasswordPage from "../modules/auth/ForgotPasswordPage.jsx";
import LoginPage from "../modules/auth/LoginPage.jsx";
import ProfilePage from "../modules/auth/ProfilePage.jsx";
import ProtectedRoute from "../modules/auth/ProtectedRoute.jsx";
import RegisterPage from "../modules/auth/RegisterPage.jsx";
import ResetPasswordPage from "../modules/auth/ResetPasswordPage.jsx";
import ExplorePage from "../modules/catalog/ExplorePage.jsx";
import ArtistUploadPage from "../modules/artist/ArtistUploadPage.jsx";
import ModerationPage from "../modules/moderation/ModerationPage.jsx";
import AdminSongsPage from "../modules/moderation/AdminSongsPage.jsx";
import { restoreAuthSession } from "../modules/auth/authApi.js";

export default function App() {
  useEffect(() => {
    void restoreAuthSession();
  }, []);

  return (
    <AppShell>
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/explore" element={<ExplorePage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />
        <Route path="/reset-password" element={<ResetPasswordPage />} />
        <Route
          path="/profile"
          element={
            <ProtectedRoute>
              <ProfilePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/artist/upload"
          element={
            <ProtectedRoute roles={["ARTIST"]}>
              <ArtistUploadPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/submissions"
          element={
            <ProtectedRoute roles={["ADMIN"]}>
              <ModerationPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/songs"
          element={
            <ProtectedRoute roles={["ADMIN"]}>
              <AdminSongsPage />
            </ProtectedRoute>
          }
        />
        <Route path="*" element={<PlaceholderPage />} />
      </Routes>
    </AppShell>
  );
}

