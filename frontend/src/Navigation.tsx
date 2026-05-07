import { Navigate, Route, Routes } from "react-router-dom";

import AppLayout from "@/components/Layout/AppLayout";
import { useAuth } from "@/models/auth/AuthContext";
import ProtectedRoute from "@/models/auth/ProtectedRoute";
import DashboardPage from "@/screens/Dashboard/DashboardPage";
import EmailConfirmedPage from "@/screens/EmailConfirmed/EmailConfirmedPage";
import EmployeesPage from "@/screens/Employees/EmployeesPage";
import JornadaPage from "@/screens/Jornada/JornadaPage";
import LoginPage from "@/screens/Login/LoginPage";
import ServicesPage from "@/screens/Services/ServicesPage";
import SignupPage from "@/screens/Signup/SignupPage";

function PublicOnly({ children }: { children: React.ReactNode }) {
  const { user } = useAuth();
  if (user) return <Navigate to="/" replace />;
  return <>{children}</>;
}

export default function Navigation() {
  return (
    <Routes>
      <Route
        path="/login"
        element={
          <PublicOnly>
            <LoginPage />
          </PublicOnly>
        }
      />
      <Route
        path="/signup"
        element={
          <PublicOnly>
            <SignupPage />
          </PublicOnly>
        }
      />
      <Route path="/email-confirmed" element={<EmailConfirmedPage />} />

      <Route
        element={
          <ProtectedRoute>
            <AppLayout />
          </ProtectedRoute>
        }
      >
        <Route path="/" element={<DashboardPage />} />
        <Route path="/servicios" element={<ServicesPage />} />
        <Route path="/empleados" element={<EmployeesPage />} />
        <Route path="/jornada" element={<JornadaPage />} />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
