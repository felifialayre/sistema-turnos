import { Link, useNavigate, useParams } from "react-router-dom";

import { useClientAuth } from "@/models/auth/AuthContext";
import { UserRole } from "@/models/enums";

interface PublicNavProps {
  authenticated?: boolean;
  userInitials?: string;
}

export default function PublicNav({ authenticated = false, userInitials = "AG" }: PublicNavProps) {
  const { user, logout } = useClientAuth();
  const navigate = useNavigate();
  const { slug: paramSlug } = useParams<{ slug?: string }>();
  const storageSlug = (() => {
    try {
      const raw = localStorage.getItem("turnosapp_public_booking_provider");
      return raw ? (JSON.parse(raw) as { slug?: string }).slug ?? null : null;
    } catch { return null; }
  })();
  const slug = paramSlug ?? storageSlug;

  const isClientUser = !!user && user.role === UserRole.USER;
  const isAuthenticated = authenticated || isClientUser;
  const initials = user?.nombre
    ? user.nombre
        .split(" ")
        .filter(Boolean)
        .map((part) => part[0])
        .slice(0, 2)
        .join("")
        .toUpperCase()
    : userInitials;

  const handleLogout = () => {
    logout();
    navigate(slug ? `/p/${slug}` : "/", { replace: true });
  };

  return (
    <nav className="pt-topnav">
      <Link to={slug ? `/p/${slug}` : "/"} className="pt-logo" style={{ display: "flex", alignItems: "center", gap: 8, textDecoration: "none" }}>
        <div style={{
          width: 32, height: 32, background: "var(--pt-teal)", borderRadius: 8,
          display: "flex", alignItems: "center", justifyContent: "center", fontSize: 16, flexShrink: 0,
        }}>📅</div>
        <span style={{ fontSize: 18, fontWeight: 600, color: "var(--pt-teal-dark)" }}>TurnosApp</span>
      </Link>
      {isAuthenticated ? (
        <div style={{ display: "flex", alignItems: "center", gap: 24 }}>
          <Link to="/mis-turnos" className="pt-nav-link">Mis turnos</Link>
          <Link to="/cliente/perfil" className="pt-nav-link">Perfil</Link>
          <button type="button" className="pt-btn pt-btn-ghost" onClick={handleLogout}>
            Cerrar sesión
          </button>
          <div className="pt-avatar" style={{ width: 36, height: 36, fontSize: 13, cursor: "pointer" }}>
            {initials}
          </div>
        </div>
      ) : (
        <div className="pt-nav-actions">
          <Link to={slug ? `/cliente/login?slug=${slug}` : "/cliente/login"} className="pt-btn pt-btn-ghost">Iniciar sesión</Link>
          <Link to={slug ? `/cliente/registro?slug=${slug}` : "/cliente/registro"} className="pt-btn pt-btn-primary">Registrarse</Link>
        </div>
      )}
    </nav>
  );
}
