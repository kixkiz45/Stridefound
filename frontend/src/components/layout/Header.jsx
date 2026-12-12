import { NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import { isAdmin } from "../../features/admin/adminReviewState.mjs";
import "./Header.css";

const tabClass = ({ isActive }) =>
  isActive ? "app-header__tab app-header__tab--active" : "app-header__tab";

export default function Header() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  async function handleLogout() {
    await logout();
    navigate("/login", { replace: true });
  }

  return (
    <header className="app-header">
      <h1 className="app-header__title">Stridefound</h1>
      {user ? (
        <nav className="app-header__nav">
          <NavLink to="/" end className={tabClass}>
            Home
          </NavLink>
          <NavLink to="/browse" className={tabClass}>
            Browse
          </NavLink>
          <NavLink to="/report" className={tabClass}>
            Report Item
          </NavLink>
          <NavLink to="/my-reports" className={tabClass}>
            My Reports
          </NavLink>
          {isAdmin(user) && (
            <NavLink to="/admin/reports" className={tabClass}>
              Admin
            </NavLink>
          )}
          <button
            type="button"
            className="app-header__tab app-header__logout"
            onClick={handleLogout}
          >
            Log out
          </button>
        </nav>
      ) : (
        <nav className="app-header__nav">
          <NavLink to="/login" className={tabClass}>
            Log in
          </NavLink>
          <NavLink to="/create-account" className={tabClass}>
            Create account
          </NavLink>
        </nav>
      )}
    </header>
  );
}
