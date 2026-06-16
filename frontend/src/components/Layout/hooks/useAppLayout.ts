import { useEffect, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";

import { useAuth } from "@/models/auth/AuthContext";
import { api } from "@/services/apiClient";

import { useNotificationsWatcher } from "../useNotificationsWatcher";

export function useAppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const { unread, toasts, dismissToast } = useNotificationsWatcher();
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);
  const [perfilIncompleto, setPerfilIncompleto] = useState(false);

  useEffect(() => {
    api.get<{ nombreLocal: string | null }>("/profile")
      .then((p) => setPerfilIncompleto(!p.nombreLocal))
      .catch(() => {});
  }, [location.pathname]);

  const navItems = [
    { to: "/", label: "Dashboard", icon: "🏠", ready: true },
    { to: "/agenda", label: "Agenda", icon: "📅", ready: true },
    { to: "/servicios", label: "Servicios", icon: "🛎️", ready: true },
    ...(user?.hasEmployees ? [{ to: "/empleados", label: "Equipo", icon: "👤", ready: true }] : []),
    { to: "/clientes", label: "Clientes", icon: "👥", ready: true },
    { to: "/notificaciones", label: "Notificaciones", icon: "🔔", ready: true },
    { to: "/jornada", label: "Jornada laboral", icon: "🕒", ready: true },
    { to: "/telegram", label: "Telegram", icon: "🤖", ready: true },
    { to: "/perfil", label: "Mi perfil", icon: "⚙️", ready: true },
  ];

  const handleLogout = () => {
    logout();
    navigate("/login", { replace: true });
  };

  return { user, unread, toasts, dismissToast, isSidebarOpen, setIsSidebarOpen, perfilIncompleto, navItems, handleLogout };
}

export type UseAppLayoutReturn = ReturnType<typeof useAppLayout>;
