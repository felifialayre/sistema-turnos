import { Link } from "react-router-dom";

interface PublicNavProps {
  authenticated?: boolean;
  userInitials?: string;
}

export default function PublicNav({ authenticated = false, userInitials = "AG" }: PublicNavProps) {
  return (
    <nav className="pt-topnav">
      <Link to="/" className="pt-logo" style={{ display: "flex", alignItems: "center", gap: 8, textDecoration: "none" }}>
        <div style={{
          width: 32, height: 32, background: "var(--pt-teal)", borderRadius: 8,
          display: "flex", alignItems: "center", justifyContent: "center", fontSize: 16, flexShrink: 0,
        }}>📅</div>
        <span style={{ fontSize: 18, fontWeight: 600, color: "var(--pt-teal-dark)" }}>TurnosApp</span>
      </Link>
      {authenticated ? (
        <div style={{ display: "flex", alignItems: "center", gap: 24 }}>
          <Link to="/mis-turnos" className="pt-nav-link">Mis turnos</Link>
          <Link to="/perfil" className="pt-nav-link">Perfil</Link>
          <div className="pt-avatar" style={{ width: 36, height: 36, fontSize: 13, cursor: "pointer" }}>
            {userInitials}
          </div>
        </div>
      ) : (
        <div className="pt-nav-actions">
          <Link to="/cliente/login" className="pt-btn pt-btn-ghost">Iniciar sesión</Link>
          <Link to="/cliente/registro" className="pt-btn pt-btn-primary">Registrarse</Link>
        </div>
      )}
    </nav>
  );
}
