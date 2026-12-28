import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import AuthField from "./AuthField.jsx";
import AuthFrame, { AuthLink } from "./AuthFrame.jsx";
import AuthNotice from "./AuthNotice.jsx";
import { getApiErrorMessage, login } from "./authApi.js";

export default function LoginPage() {
  const [values, setValues] = useState({ email: "", password: "" });
  const [error, setError] = useState("");
  const location = useLocation();
  const navigate = useNavigate();

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    try {
      await login(values);
      navigate(location.state?.from?.pathname || "/", { replace: true });
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, "Sign in failed. Check your details and try again."));
    }
  }

  function updateField(event) {
    setValues((current) => ({ ...current, [event.target.name]: event.target.value }));
  }

  return (
    <AuthFrame
      eyebrow="Welcome back"
      title="Sign in to Svara"
      description="Use your email and password to continue to your account."
      footer={<>New to Svara? <AuthLink to="/register">Create an account</AuthLink></>}
    >
      {location.state?.message && <AuthNotice success>{location.state.message}</AuthNotice>}
      <form className="space-y-4" onSubmit={handleSubmit}>
        <AuthField
          label="Email"
          name="email"
          type="email"
          value={values.email}
          onChange={updateField}
          autoComplete="email"
        />
        <AuthField
          label="Password"
          name="password"
          type="password"
          value={values.password}
          onChange={updateField}
          autoComplete="current-password"
          maxLength={72}
        />
        <div className="flex justify-end">
          <Link className="text-xs text-muted hover:text-white" to="/forgot-password">
            Forgot password?
          </Link>
        </div>
        <AuthNotice>{error}</AuthNotice>
        <button className="primary-button w-full" type="submit">Sign in</button>
      </form>
    </AuthFrame>
  );
}

