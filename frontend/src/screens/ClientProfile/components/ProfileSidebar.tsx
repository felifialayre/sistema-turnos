import { Link } from "react-router-dom";

interface ProfileSidebarProps {
  initials?: string;
  fullName?: string;
  email?: string;
}

const ITEMS = [
  { icon: "👤", label: "Datos personales", to: "/perfil", active: true },
  { icon: "📅", label: "Mis turnos", to: "/mis-turnos" },
  { icon: "🔔", label: "Notificaciones", to: "#" },
  { icon: "🔒", label: "Seguridad", to: "#" },
];

export default function ProfileSidebar({ initials = "U", fullName = "Usuario", email = "" }: ProfileSidebarProps) {
  return (
    <div>
      <div
        className="pt-card"
        style={{ textAlign: "center", marginBottom: 16 }}
      >
        <div
          style={{
            width: 72,
            height: 72,
            borderRadius: "50%",
            background: "var(--pt-teal-light)",
            color: "var(--pt-teal-dark)",
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            fontSize: 28,
            fontWeight: 700,
            margin: "0 auto 12px",
            border: "3px solid var(--pt-teal)",
          }}
        >
          {initials}
        </div>
        <div style={{ fontSize: 18, fontWeight: 700 }}>{fullName}</div>
        <div className="pt-text-muted">{email}</div>
      </div>
      <div className="pt-card" style={{ padding: 8 }}>
        {ITEMS.map((it) => (
          <Link
            key={it.label}
            to={it.to}
            style={{
              display: "flex",
              alignItems: "center",
              gap: 12,
              padding: "12px 16px",
              borderRadius: "var(--pt-radius-sm)",
              fontSize: 14,
              fontWeight: 500,
              textDecoration: "none",
              color: it.active ? "var(--pt-teal-dark)" : "var(--pt-gray-600)",
              background: it.active ? "var(--pt-teal-light)" : "transparent",
            }}
          >
            {it.icon} {it.label}
          </Link>
        ))}
        <Link
          to="/"
          style={{
            display: "flex",
            alignItems: "center",
            gap: 12,
            padding: "16px 16px 12px",
            borderRadius: "var(--pt-radius-sm)",
            fontSize: 14,
            fontWeight: 500,
            color: "var(--pt-danger)",
            textDecoration: "none",
            marginTop: 8,
            borderTop: "1px solid var(--pt-gray-200)",
          }}
        >
          Cerrar sesión
        </Link>
      </div>
    </div>
  );
}
