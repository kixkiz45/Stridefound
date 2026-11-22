import { Navigate, Route, Routes } from "react-router-dom";
import { useAuth } from "./context/AuthContext";
import AppLayout from "./components/layout/AppLayout";
import ProtectedRoute from "./components/routing/ProtectedRoute";
import GuestRoute from "./components/routing/GuestRoute";
import AdminRoute from "./components/routing/AdminRoute";
import AdminReviewPage from "./features/admin/AdminReviewPage";
import LoginPage from "./pages/LoginPage";
import CreateAccountPage from "./pages/CreateAccountPage";
import HomePage from "./pages/HomePage";
import BrowsePage from "./features/browse/BrowsePage";
import ReportPage from "./pages/ReportPage";
import EditReportPage from "./pages/EditReportPage";
import MyReportsPage from "./pages/MyReportsPage";
import PossibleMatchesPage from "./features/matching/PossibleMatchesPage";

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
        {/* Browse uses the existing login check, just like the other signed-in pages. */}
        <Route
          path="/browse"
          element={
            <ProtectedRoute>
              <BrowsePage />
            </ProtectedRoute>
          }
        />
        {/* /report?type=lost|found (the Home page links set the type). */}
        <Route
          path="/report"
          element={
            <ProtectedRoute>
              <ReportPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/my-reports"
          element={
            <ProtectedRoute>
              <MyReportsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/my-reports/:id/edit"
          element={
            <ProtectedRoute>
              <EditReportPage />
            </ProtectedRoute>
          }
        />
        {/* Linked from each active lost report on My Reports. */}
        <Route
          path="/my-reports/:id/matches"
          element={
            <ProtectedRoute>
              <PossibleMatchesPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/reports"
          element={
            <AdminRoute>
              <AdminReviewPage />
            </AdminRoute>
          }
        />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}

export default App
