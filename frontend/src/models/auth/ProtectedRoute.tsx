import type { ReactNode } from "react";
import { Navigate, useLocation } from "react-router-dom";

import { useAuth } from "./AuthContext";
import { UserRole } from "@/models/enums";
import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

export default function ProtectedRoute({ children }: { children: ReactNode }) {
  const { user } = useAuth();
  const loc = useLocation();
  if (!user) return <Navigate to="/login" replace state={{ from: loc.pathname }} />;
  if (user.role !== UserRole.ADMIN) {
    const provider = readPublicBookingProvider();
    const destination = provider?.slug ? `/p/${provider.slug}` : "/mis-turnos";
    return <Navigate to={destination} replace />;
  }
  return <>{children}</>;
}