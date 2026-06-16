import type { ReactNode } from "react";
import { Navigate } from "react-router-dom";

import { useAuth } from "./AuthContext";
import { UserRole } from "@/models/enums";

export default function ClientProtectedRoute({ children }: { children: ReactNode }) {
  const { user } = useAuth();

  if (!user) return <Navigate to="/cliente/login" replace />;
  if (user.role === UserRole.ADMIN) return <Navigate to="/" replace />;

  return <>{children}</>;
}