import { Link } from "react-router-dom";
import { useAuth } from "@/models/auth/AuthContext";

const ITEMS = [
  { icon: "👤", label: "Datos personales", to: "/cliente/perfil", active: true },
  { icon: "📅", label: "Mis turnos", to: "/mis-turnos" },
];

export default function ProfileSidebar() {
  const { user, logout } = useAuth();
  const slug = (() => {
    try {
      const raw = localStorage.getItem("turnosapp_public_booking_provider");
      return raw ? (JSON.parse(raw) as { slug?: string }).slug ?? "" : "";
    } catch { return ""; }
  })();

  const handleLogout = () => {
    logout();
  };
  const initials = user?.nombre
    ? user.nombre.split(" ").filter(Boolean).map((p) => p[0]).slice(0, 2).join("").toUpperCase()
    : "?";
  const fullName = user?.nombre ?? "Usuario";
  const email = user?.username ?? "";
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
          to={slug ? `/p/${slug}` : "/"}
          onClick={handleLogout}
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
