import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { apiClient } from "../../shared/api/client.js";
import AuthField from "./AuthField.jsx";
import AuthNotice from "./AuthNotice.jsx";
import { getApiErrorMessage, logout } from "./authApi.js";
import { useAuthStore } from "./authStore.js";

function splitList(value) {
  return value.split(",").map((item) => item.trim()).filter(Boolean);
}

export default function ProfilePage() {
  const user = useAuthStore((state) => state.user);
  const setUser = useAuthStore((state) => state.setUser);
  const clearSession = useAuthStore((state) => state.clearSession);
  const navigate = useNavigate();
  const [displayName, setDisplayName] = useState(user.displayName || "");
  const [genres, setGenres] = useState(user.preferences.preferredGenres.join(", "));
  const [languages, setLanguages] = useState(user.preferences.preferredLanguages.join(", "));
  const [dailyLimit, setDailyLimit] = useState(user.preferences.dailyListeningLimitSeconds || "");
  const [remindersEnabled, setRemindersEnabled] = useState(user.preferences.remindersEnabled);
  const [profileError, setProfileError] = useState("");
  const [profileSuccess, setProfileSuccess] = useState("");
  const [preferencesError, setPreferencesError] = useState("");
  const [preferencesSuccess, setPreferencesSuccess] = useState("");
  const [passwordError, setPasswordError] = useState("");
  const [imageError, setImageError] = useState("");

  async function saveProfile(event) {
    event.preventDefault();
    setProfileError("");
    setProfileSuccess("");
    try {
      const response = await apiClient.patch("/users/me", { displayName });
      setUser(response.data.data);
      setProfileSuccess("Profile updated.");
    } catch (error) {
      setProfileError(getApiErrorMessage(error, "Profile could not be updated."));
    }
  }

  async function savePreferences(event) {
    event.preventDefault();
    setPreferencesError("");
    setPreferencesSuccess("");
    const parsedLimit = dailyLimit === "" ? null : Number(dailyLimit);
    if (parsedLimit !== null && (!Number.isInteger(parsedLimit) || parsedLimit < 60 || parsedLimit > 86400)) {
      setPreferencesError("Daily listening limit must be between 60 and 86,400 seconds.");
      return;
    }
    try {
      const response = await apiClient.put("/users/me/preferences", {
        preferredGenres: splitList(genres),
        preferredLanguages: splitList(languages),
        dailyListeningLimitSeconds: parsedLimit,
        remindersEnabled,
      });
      setUser({ ...user, preferences: response.data.data });
      setPreferencesSuccess("Listening preferences saved.");
    } catch (error) {
      setPreferencesError(getApiErrorMessage(error, "Preferences could not be saved."));
    }
  }

  async function changePassword(event) {
    event.preventDefault();
    setPasswordError("");
    const form = new FormData(event.currentTarget);
    const currentPassword = form.get("currentPassword");
    const newPassword = form.get("newPassword");
    const confirmPassword = form.get("confirmPassword");
    if (newPassword !== confirmPassword) {
      setPasswordError("New passwords do not match.");
      return;
    }
    try {
      await apiClient.put("/users/me/password", { currentPassword, newPassword });
      await logout();
      clearSession();
      navigate("/login", {
        replace: true,
        state: { message: "Password changed. Sign in again with your new password." },
      });
    } catch (error) {
      setPasswordError(getApiErrorMessage(error, "Password could not be changed."));
    }
  }

  async function uploadImage(event) {
    event.preventDefault();
    setImageError("");
    const formElement = event.currentTarget;
    const file = formElement.elements.profileImage.files[0];
    if (!file) {
      setImageError("Choose a JPEG or PNG image first.");
      return;
    }
    const formData = new FormData();
    formData.append("file", file);
    try {
      const response = await apiClient.post("/users/me/profile-image", formData);
      setUser(response.data.data);
      formElement.reset();
    } catch (error) {
      setImageError(getApiErrorMessage(error, "Profile image could not be uploaded."));
    }
  }

  return (
    <section className="mx-auto max-w-3xl py-4">
      <p className="section-label">Your account</p>
      <h1 className="mt-2 text-3xl font-medium tracking-[-0.05em]">Profile & preferences</h1>
      <p className="mt-2 text-sm text-muted">Signed in as {user.email} · {user.role}</p>

      <div className="mt-8 grid gap-5">
        <form className="profile-card" onSubmit={saveProfile}>
          <h2 className="text-lg font-medium">Profile</h2>
          {user.profileImageUrl && (
            <img className="mt-4 size-20 rounded-full object-cover" src={user.profileImageUrl} alt="Your profile" />
          )}
          <div className="mt-4">
            <AuthField
              label="Display name"
              name="displayName"
              value={displayName}
              onChange={(event) => setDisplayName(event.target.value)}
              autoComplete="nickname"
              required={false}
              maxLength={100}
            />
          </div>
          <AuthNotice>{profileError}</AuthNotice>
          <AuthNotice success>{profileSuccess}</AuthNotice>
          <button className="secondary-button mt-4" type="submit">Save profile</button>
        </form>

        <form className="profile-card" onSubmit={uploadImage}>
          <h2 className="text-lg font-medium">Profile picture</h2>
          <p className="mt-1 text-sm text-muted">JPEG or PNG, up to 5 MB and 4096 × 4096 pixels.</p>
          <input
            className="mt-4 block w-full text-sm text-muted file:mr-3 file:rounded-lg file:border-0 file:bg-white/[0.08] file:px-3 file:py-2 file:text-sm file:text-white"
            type="file"
            name="profileImage"
            accept="image/jpeg,image/png"
            aria-label="Choose profile picture"
          />
          <AuthNotice>{imageError}</AuthNotice>
          <button className="secondary-button mt-4" type="submit">Upload picture</button>
        </form>

        <form className="profile-card space-y-4" onSubmit={savePreferences}>
          <h2 className="text-lg font-medium">Listening preferences</h2>
          <AuthField
            label="Preferred genres (comma-separated)"
            name="genres"
            value={genres}
            onChange={(event) => setGenres(event.target.value)}
            autoComplete="off"
            required={false}
          />
          <AuthField
            label="Preferred languages (comma-separated)"
            name="languages"
            value={languages}
            onChange={(event) => setLanguages(event.target.value)}
            autoComplete="off"
            required={false}
          />
          <AuthField
            label="Daily listening limit in seconds (optional)"
            name="dailyLimit"
            type="number"
            value={dailyLimit}
            onChange={(event) => setDailyLimit(event.target.value)}
            autoComplete="off"
            required={false}
            min={60}
            max={86400}
            placeholder="60–86400"
          />
          <label className="flex items-center gap-3 text-sm text-white/85">
            <input
              type="checkbox"
              checked={remindersEnabled}
              onChange={(event) => setRemindersEnabled(event.target.checked)}
              className="size-4 accent-[#c5f36b]"
            />
            Enable listening reminders
          </label>
          <AuthNotice>{preferencesError}</AuthNotice>
          <AuthNotice success>{preferencesSuccess}</AuthNotice>
          <button className="secondary-button" type="submit">Save preferences</button>
        </form>

        <form className="profile-card space-y-4" onSubmit={changePassword}>
          <h2 className="text-lg font-medium">Change password</h2>
          <AuthField label="Current password" name="currentPassword" type="password" autoComplete="current-password" maxLength={72} />
          <AuthField label="New password" name="newPassword" type="password" autoComplete="new-password" minLength={12} maxLength={72} />
          <AuthField label="Confirm new password" name="confirmPassword" type="password" autoComplete="new-password" minLength={12} maxLength={72} />
          <AuthNotice>{passwordError}</AuthNotice>
          <button className="secondary-button" type="submit">Change password</button>
        </form>
      </div>
    </section>
  );
}

