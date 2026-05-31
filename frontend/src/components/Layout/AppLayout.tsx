import { useEffect, useState } from "react";
import { Dropdown, Offcanvas } from "react-bootstrap";
import { Link, NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";

import { useAuth } from "@/models/auth/AuthContext";
import { api } from "@/services/apiClient";

import NotificationToasts from "./NotificationToasts";
import { useNotificationsWatcher } from "./useNotificationsWatcher";

export default function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const { unread, toasts, dismissToast } = useNotificationsWatcher();
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);
  const [perfilIncompleto, setPerfilIncompleto] = useState(false);

  // Re-chequea el perfil cada vez que cambia la ruta dentro de la admin.
  // Así, si el prestador completa el perfil en /perfil y vuelve a /agenda, el
  // cartel se actualiza solo. Y si llega de cualquier forma (saltó onboarding,
  // entró por URL directa, refresh), igual aparece el aviso si no configuró.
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

  const sidebar = (
    <aside className="app-sidebar">
      <div className="d-flex align-items-center gap-2 mb-4 px-2">
        <Link to="/dashboard" style={{ display: "flex", alignItems: "center", gap: 8, textDecoration: "none", color: "inherit" }}>
          <div className="brand-logo">📅</div>
          <div>
            <div className="brand-title">TurnosApp</div>
            <div className="brand-sub">Panel prestador</div>
          </div>
        </Link>
      </div>
      <nav className="d-flex flex-column gap-1">
        {navItems.map((item) =>
          item.ready ? (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === "/"}
              className={({ isActive }) => `nav-link ${isActive ? "active" : ""}`}
              onClick={() => setIsSidebarOpen(false)}
            >
              <span>{item.icon}</span>
              <span>{item.label}</span>
              {item.to === "/notificaciones" && unread > 0 && (
                <span
                  className="ms-auto rounded-circle"
                  aria-label="Tenés notificaciones sin leer"
                  style={{ width: 9, height: 9, background: "var(--error)", display: "block" }}
                />
              )}
            </NavLink>
          ) : (
            <span key={item.to} className="nav-link disabled" style={{ opacity: 0.4, cursor: "not-allowed" }}>
              <span>{item.icon}</span>
              <span>{item.label}</span>
              <span className="ms-auto" style={{ fontSize: 10 }}>
                Próximamente
              </span>
            </span>
          ),
        )}
      </nav>
    </aside>
  );

  const handleLogout = () => {
    logout();
    navigate("/login", { replace: true });
  };

  return (
    <div className="d-flex" style={{ minHeight: "100vh" }}>
      <NotificationToasts toasts={toasts} onDismiss={dismissToast} />
      <div className="d-none d-lg-block">{sidebar}</div>

      <Offcanvas
        show={isSidebarOpen}
        onHide={() => setIsSidebarOpen(false)}
        className="d-lg-none"
        style={{ background: "var(--navy-900)" }}
      >
        <Offcanvas.Body className="p-0">{sidebar}</Offcanvas.Body>
      </Offcanvas>

      <div className="flex-grow-1 d-flex flex-column" style={{ minWidth: 0 }}>
        <header className="app-topbar">
          <button className="btn btn-link d-lg-none p-0 me-2" onClick={() => setIsSidebarOpen(true)} aria-label="Abrir menú">
            <span style={{ fontSize: 22 }}>☰</span>
          </button>
          <div className="fw-semibold">Hola, {user?.nombre} 👋</div>
          <div className="d-flex align-items-center gap-3">
            <Link
              to="/notificaciones"
              className="position-relative text-decoration-none"
              style={{ color: "var(--gray-600)" }}
            >
              <span style={{ fontSize: 20 }}>🔔</span>
              {unread > 0 && (
                <span
                  className="position-absolute translate-middle rounded-circle"
                  aria-label="Tenés notificaciones sin leer"
                  style={{
                    top: 4,
                    left: "100%",
                    width: 10,
                    height: 10,
                    background: "var(--error)",
                    border: "2px solid #fff",
                  }}
                />
              )}
            </Link>
            <Dropdown align="end">
              <Dropdown.Toggle variant="link" className="text-decoration-none p-0" style={{ color: "var(--navy-900)" }}>
                <span
                  className="d-inline-flex align-items-center justify-content-center rounded-circle"
                  style={{
                    width: 36,
                    height: 36,
                    background: "var(--teal-50)",
                    color: "var(--teal-600)",
                    fontWeight: 600,
                  }}
                >
                  {user?.nombre?.[0]?.toUpperCase() ?? "U"}
                </span>
              </Dropdown.Toggle>
              <Dropdown.Menu>
                <Dropdown.Header>{user?.username}</Dropdown.Header>
                <Dropdown.Divider />
                <Dropdown.Item onClick={handleLogout}>Cerrar sesión</Dropdown.Item>
              </Dropdown.Menu>
            </Dropdown>
          </div>
        </header>
        <main className="app-content flex-grow-1">
          {perfilIncompleto && (
            <div
              role="status"
              className="alert d-flex align-items-center justify-content-between gap-3 mb-4 py-3 px-4"
              style={{
                background: "#fffbeb",
                border: "1px solid #fde68a",
                borderRadius: 10,
              }}
            >
              <div style={{ fontSize: 14, color: "#92400e" }}>
                <strong>⚠️ Completá el perfil de tu local</strong>
                <span style={{ marginLeft: 8, fontWeight: 400 }}>
                  Tus clientes aún no pueden ver el nombre ni el horario de tu local.
                </span>
              </div>
              <Link
                to="/perfil"
                className="btn btn-sm fw-semibold"
                style={{
                  background: "#f59e0b",
                  color: "white",
                  border: "none",
                  whiteSpace: "nowrap",
                  fontSize: 13,
                }}
              >
                Completar perfil
              </Link>
            </div>
          )}
          <Outlet />
        </main>
      </div>
    </div>
  );
}
