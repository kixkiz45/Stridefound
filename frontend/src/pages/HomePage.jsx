import { useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function HomePage() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  async function handleLogout() {
    await logout();
    navigate("/login", { replace: true });
  }

  return (
    <div className="auth-card">
      <h2>Welcome</h2>
      <p>
        Logged in as {user.name} ({user.email})
      </p>
      <button type="button" className="btn-primary" onClick={handleLogout}>
        Log out
      </button>
    </div>
  );
}
