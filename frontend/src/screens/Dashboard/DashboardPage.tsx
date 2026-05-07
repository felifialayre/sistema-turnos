import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";

import { useAuth } from "@/models/auth/AuthContext";
import { servicesApi } from "@/services/servicesApi";
import type { Service } from "@/services/types";

export default function DashboardPage() {
  const { user } = useAuth();
  const [services, setServices] = useState<Service[]>([]);
  const [searchParams, setSearchParams] = useSearchParams();
  const [showVerified, setShowVerified] = useState(false);
  const copyToClipboard = (text: string) => {
    navigator.clipboard.writeText(text);
    alert("¡Copiado al portapapeles!");
  };

  useEffect(() => {
    if (searchParams.get("verified") === "true") {
      setShowVerified(true);
      setSearchParams({}, { replace: true });
    }
  }, [searchParams, setSearchParams]);

  useEffect(() => {
    servicesApi
      .list()
      .then(setServices)
      .catch(() => setServices([]));
  }, []);

  const stats = [
    { label: "Servicios activos", value: services.filter((s) => s.active).length, hint: `${services.length} en total` },
    { label: "Turnos hoy", value: "-", hint: "Próximamente" },
    { label: "Clientes", value: "-", hint: "Próximamente" },
    { label: "Notificaciones", value: "-", hint: "Próximamente" },
  ];

  return (
    <div className="container-fluid p-0">
      {/* Toast de cuenta verificada */}
      {showVerified && (
        <div
          style={{
            position: "fixed",
            top: 24,
            right: 24,
            zIndex: 9999,
            background: "#fff",
            borderRadius: 12,
            boxShadow: "0 4px 24px rgba(0,0,0,.15)",
            padding: "16px 20px",
            minWidth: 300,
            maxWidth: 380,
            display: "flex",
            alignItems: "flex-start",
            gap: 12,
            borderLeft: "4px solid var(--teal-400)",
          }}
        >
          <div
            style={{
              width: 36,
              height: 36,
              borderRadius: "50%",
              background: "rgba(20,184,166,.12)",
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              flexShrink: 0,
            }}
          >
            <svg
              width="18"
              height="18"
              viewBox="0 0 24 24"
              fill="none"
              stroke="#14b8a6"
              strokeWidth="2.5"
              strokeLinecap="round"
              strokeLinejoin="round"
            >
              <polyline points="20 6 9 17 4 12" />
            </svg>
          </div>
          <div className="flex-grow-1">
            <div style={{ fontSize: 14, fontWeight: 600, color: "var(--navy-900)" }}>¡Cuenta verificada!</div>
            <div style={{ fontSize: 13, color: "var(--gray-400)", marginTop: 2 }}>
              Tu email fue confirmado. Ya podés usar TurnosApp.
            </div>
          </div>
          <button
            onClick={() => setShowVerified(false)}
            style={{
              background: "none",
              border: "none",
              cursor: "pointer",
              color: "var(--gray-400)",
              fontSize: 20,
              lineHeight: 1,
              padding: 0,
            }}
          >
            ×
          </button>
        </div>
      )}

      <div className="d-flex flex-wrap align-items-end justify-content-between mb-4 gap-2">
        <div>
          <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
            Dashboard
          </h1>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            Rubro: <span className="chip">{user?.rubro}</span>
          </p>
        </div>
      </div>

      <div className="row g-3">
        {stats.map((s) => (
          <div key={s.label} className="col-12 col-sm-6 col-xl-3">
            <div className="card-soft p-3">
              <div
                style={{ fontSize: 12, color: "var(--gray-400)", textTransform: "uppercase", letterSpacing: ".05em" }}
              >
                {s.label}
              </div>
              <div style={{ fontSize: 32, fontWeight: 600, color: "var(--navy-900)" }}>{s.value}</div>
              <div style={{ fontSize: 12, color: "var(--gray-600)" }}>{s.hint}</div>
            </div>
          </div>
        ))}
      </div>

      <div className="row g-3 mt-4">
        <div className="col-12 col-lg-6">
          <div className="card-soft p-4">
            <h5 className="fw-bold mb-3">🤖 Tu Bot de Telegram</h5>
            <p className="text-muted small">Compartí este link con tus clientes para que reserven vía Telegram.</p>
            <div className="input-group mb-2">
              <input 
                type="text" 
                className="form-control bg-light" 
                value={user?.telegramBotLink || ""} 
                readOnly 
              />
              <button 
                className="btn btn-outline-teal" 
                onClick={() => copyToClipboard(user?.telegramBotLink || "")}
              >
                Copiar
              </button>
            </div>
            <a href={user?.telegramBotLink} target="_blank" rel="noreferrer" className="small text-teal-600">
              Probar mi bot →
            </a>
          </div>
        </div>

        <div className="col-12 col-lg-6">
          <div className="card-soft p-4">
            <h5 className="fw-bold mb-3">🌐 Página de Reservas</h5>
            <p className="text-muted small">Link directo a tu catálogo web para redes sociales.</p>
            <div className="input-group">
              <input 
                type="text" 
                className="form-control bg-light" 
                value={user?.publicBookingUrl || ""} 
                readOnly 
              />
              <button 
                className="btn btn-outline-teal" 
                onClick={() => copyToClipboard(user?.publicBookingUrl || "")}
              >
                Copiar
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
