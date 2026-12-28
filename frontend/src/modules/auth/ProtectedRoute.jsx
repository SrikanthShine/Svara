import { Navigate, useLocation } from "react-router-dom";
import { useAuthStore } from "./authStore.js";

export default function ProtectedRoute({ children, roles }) {
  const initialized = useAuthStore((state) => state.initialized);
  const user = useAuthStore((state) => state.user);
  const location = useLocation();

  if (!initialized) {
    return (
      <div className="grid min-h-[55vh] place-items-center text-sm text-muted" role="status">
        Checking your session…
      </div>
    );
  }
  if (!user) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }
  if (roles && !roles.includes(user.role)) {
    return (
      <div className="grid min-h-[55vh] place-items-center text-center">
        <div>
          <h1 className="text-xl font-medium">This page is for authorized accounts</h1>
          <p className="mt-2 text-sm text-muted">Your account does not have permission to view this page.</p>
        </div>
      </div>
    );
  }
  return children;
}

