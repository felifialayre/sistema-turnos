import { Link } from "react-router-dom";

interface PublicNavProps {
  authenticated?: boolean;
  userInitials?: string;
}

export default function PublicNav({ authenticated = false, userInitials = "AG" }: PublicNavProps) {
  return (
    <nav className="pt-topnav">
      <Link to="/" className="pt-logo">
        <div className="pt-logo-dot" />
        TurnosApp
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
          <Link to="/ingresar" className="pt-btn pt-btn-ghost">Iniciar sesión</Link>
          <Link to="/crear-cuenta" className="pt-btn pt-btn-primary">Registrarse</Link>
        </div>
      )}
    </nav>
  );
}
