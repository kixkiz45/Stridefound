import { Navigate, Route, Routes } from "react-router-dom";
import { useAuth } from "./context/AuthContext";
import AppLayout from "./components/layout/AppLayout";
import ProtectedRoute from "./components/routing/ProtectedRoute";
import GuestRoute from "./components/routing/GuestRoute";
import LoginPage from "./pages/LoginPage";
import CreateAccountPage from "./pages/CreateAccountPage";
import HomePage from "./pages/HomePage";
import ComingSoonPage from "./pages/ComingSoonPage";

function App() {
  const { isLoading } = useAuth();

  if (isLoading) {
    return <div className="page">Loading...</div>;
  }

  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route
          path="/login"
          element={
            <GuestRoute>
              <LoginPage />
            </GuestRoute>
          }
        />
        <Route
          path="/create-account"
          element={
            <GuestRoute>
              <CreateAccountPage />
            </GuestRoute>
          }
        />
        <Route
          path="/"
          element={
            <ProtectedRoute>
              <HomePage />
            </ProtectedRoute>
          }
        />
        {[
          ["/browse", "Browse"],
          ["/report", "Report Item"],
          ["/my-reports", "My Reports"],
        ].map(([path, title]) => (
          <Route
            key={path}
            path={path}
            element={
              <ProtectedRoute>
                <ComingSoonPage title={title} />
              </ProtectedRoute>
            }
          />
        ))}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}

export default App
