import { useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { apiClient } from "../../shared/api/client.js";
import AuthField from "./AuthField.jsx";
import AuthFrame, { AuthLink } from "./AuthFrame.jsx";
import AuthNotice from "./AuthNotice.jsx";
import { getApiErrorMessage } from "./authApi.js";

export default function ResetPasswordPage() {
  const [searchParams] = useSearchParams();
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [error, setError] = useState("");
  const [complete, setComplete] = useState(false);
  const navigate = useNavigate();
  const token = searchParams.get("token") || "";

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    if (!token) {
      setError("This reset link is incomplete. Request a new one.");
      return;
    }
    if (password !== confirmPassword) {
      setError("Passwords do not match.");
      return;
    }
    try {
      await apiClient.post("/auth/reset-password", { token, newPassword: password });
      setComplete(true);
      navigate("/login", {
        replace: true,
        state: { message: "Password reset. Sign in with your new password." },
      });
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, "Password reset failed. Request a new link."));
    }
  }

  return (
    <AuthFrame
      eyebrow="Account recovery"
      title="Choose a new password"
      description="Reset links expire after 30 minutes and can only be used once."
      footer={<AuthLink to="/login">Back to sign in</AuthLink>}
    >
      <form className="space-y-4" onSubmit={handleSubmit}>
        <AuthField
          label="New password"
          name="password"
          type="password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          autoComplete="new-password"
          minLength={12}
          maxLength={72}
        />
        <AuthField
          label="Confirm new password"
          name="confirmPassword"
          type="password"
          value={confirmPassword}
          onChange={(event) => setConfirmPassword(event.target.value)}
          autoComplete="new-password"
          minLength={12}
          maxLength={72}
        />
        <AuthNotice>{error}</AuthNotice>
        <button className="primary-button w-full" type="submit" disabled={complete}>
          Set new password
        </button>
      </form>
    </AuthFrame>
  );
}

