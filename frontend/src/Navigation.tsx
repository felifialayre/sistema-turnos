
import { Navigate, Route, Routes } from "react-router-dom";

import AppLayout from "@/components/Layout/AppLayout";
import ProtectedRoute from "@/models/auth/ProtectedRoute";
import { useAuth } from "@/models/auth/AuthContext";
import DashboardPage from "@/screens/Dashboard/DashboardPage";
import LoginPage from "@/screens/Login/LoginPage";
import SignupPage from "@/screens/Signup/SignupPage";
import ServicesPage from "@/screens/Services/ServicesPage";
import JornadaPage from "@/screens/Jornada/JornadaPage";
import EmailConfirmedPage from "@/screens/EmailConfirmed/EmailConfirmedPage";

function PublicOnly({ children }: { children: React.ReactNode }) {
  const { user } = useAuth();
  if (user) return <Navigate to="/" replace />;
  return <>{children}</>;
}

export default function Navigation() {
  return (
    <Routes>
      <Route path="/login"           element={<PublicOnly><LoginPage /></PublicOnly>} />
      <Route path="/signup"          element={<PublicOnly><SignupPage /></PublicOnly>} />
      <Route path="/email-confirmed" element={<EmailConfirmedPage />} />

      <Route element={<ProtectedRoute><AppLayout /></ProtectedRoute>}>
        <Route path="/"          element={<DashboardPage />} />
        <Route path="/servicios" element={<ServicesPage />} />
        <Route path="/jornada"   element={<JornadaPage />} />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
