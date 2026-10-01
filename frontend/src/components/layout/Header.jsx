import { NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import "./Header.css";

export default function Header() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  async function handleLogout() {
    await logout();
    navigate("/login", { replace: true });
  }

  return (
    <header className="app-header">
      <h1 className="app-header__title">Pace Lost and Found</h1>
      {user ? (
        <div className="app-header__account">
          <span>Logged in as {user.name}</span>
          <button type="button" onClick={handleLogout}>
            Log out
          </button>
        </div>
      ) : (
        <nav className="app-header__nav">
          <NavLink
            to="/login"
            className={({ isActive }) =>
              isActive ? "app-header__tab app-header__tab--active" : "app-header__tab"
            }
          >
            Log in
          </NavLink>
          <NavLink
            to="/create-account"
            className={({ isActive }) =>
              isActive ? "app-header__tab app-header__tab--active" : "app-header__tab"
            }
          >
            Create account
          </NavLink>
        </nav>
      )}
    </header>
  );
}
