import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";

import { useAuth } from "@/models/auth/AuthContext";
import { servicesApi } from "@/services/servicesApi";
import type { Service } from "@/services/types";

// ─── helper ──────────────────────────────────────────────────────────────────
function copyToClipboard(text: string, cb: () => void) {
  navigator.clipboard
    .writeText(text)
    .then(cb)
    .catch(() => cb());
}

// ─── StatCard ─────────────────────────────────────────────────────────────────
function StatCard({ icon, label, value, hint }: { icon: string; label: string; value: number | string; hint: string }) {
  return (
    <div className="card-soft p-3 h-100 border-0 shadow-sm">
      <div style={{ fontSize: 22, marginBottom: 6 }}>{icon}</div>
      <div
        style={{
          fontSize: 11,
          fontWeight: 600,
          color: "var(--gray-400)",
          textTransform: "uppercase",
          letterSpacing: ".05em",
          marginBottom: 4,
        }}
      >
        {label}
      </div>
      <div style={{ fontSize: 30, fontWeight: 700, color: "var(--navy-900)", lineHeight: 1 }}>{value}</div>
      <div style={{ fontSize: 11, color: "var(--gray-600)", marginTop: 6 }}>{hint}</div>
    </div>
  );
}

// ─── LinkBox ─────────────────────────────────────────────────────────────────
function LinkBox({ value, placeholder }: { value: string; placeholder?: string }) {
  const [copied, setCopied] = useState(false);

  const handleCopy = () => {
    copyToClipboard(value, () => {
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    });
  };

  return (
    <div className="input-group rounded-3 border overflow-hidden mb-2 shadow-sm" style={{ borderColor: "#eee" }}>
      <input
        type="text"
        readOnly
        value={value}
        placeholder={placeholder}
        className="form-control border-0 py-2 ps-3 text-dark"
        style={{
          fontSize: 13,
          backgroundColor: "#f8f9fa",
          fontWeight: 400,
        }}
      />
      <button
        onClick={handleCopy}
        disabled={!value}
        className="btn border-0 px-3 fw-bold text-dark"
        style={{
          fontSize: 12,
          backgroundColor: "#f8f9fa",
          borderLeft: "1px solid #eee",
          opacity: 0.8,
        }}
      >
        {copied ? "✓ Copiado" : "Copiar"}
      </button>
    </div>
  );
}

// ─── DashboardPage ────────────────────────────────────────────────────────────
export default function DashboardPage() {
  const { user } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();
  const [showVerified, setShowVerified] = useState(false);
  const [services, setServices] = useState<Service[]>([]);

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

  const activeServices = services.filter((s) => s.active).length;

  return (
    <div className="container-fluid p-0">
      {/* ── Toast verificado ── */}
      {showVerified && (
        <div className="position-fixed top-0 end-0 p-4" style={{ zIndex: 9999 }}>
          <div
            className="card border-0 border-start border-4 shadow-lg p-3 bg-white"
            style={{
              width: "100%",
              maxWidth: "380px",
              minWidth: "300px",
              borderRadius: "12px",
              borderColor: "#14b8a6 !important",
            }}
          >
            <div className="d-flex align-items-start gap-3">
              <div
                className="rounded-circle d-flex align-items-center justify-content-center flex-shrink-0"
                style={{ width: "36px", height: "36px", backgroundColor: "rgba(20, 184, 166, 0.12)" }}
              >
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#14b8a6" strokeWidth="2.5">
                  <polyline points="20 6 9 17 4 12" />
                </svg>
              </div>
              <div className="flex-grow-1">
                <div className="fw-bold" style={{ fontSize: "14px", color: "var(--navy-900)" }}>
                  ¡Cuenta verificada!
                </div>
                <div className="text-muted" style={{ fontSize: "13px" }}>
                  Tu email fue confirmado. Ya podés usar TurnosApp.
                </div>
              </div>
              <button
                onClick={() => setShowVerified(false)}
                className="btn btn-link p-0 border-0 text-muted fs-4 leading-none"
                style={{ textDecoration: "none", marginTop: "-5px" }}
              >
                &times;
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ── Header ── */}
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

      {/* ── Stats ── */}
      <div className="row g-3 mb-4">
        <div className="col-6 col-xl-3">
          <StatCard icon="🛎️" label="Servicios activos" value={activeServices} hint={`${services.length} en total`} />
        </div>
        <div className="col-6 col-xl-3">
          <StatCard icon="📅" label="Turnos hoy" value={0} hint="sin turnos pendientes" />
        </div>
        <div className="col-6 col-xl-3">
          <StatCard icon="👥" label="Clientes" value={0} hint="registrados" />
        </div>
        <div className="col-6 col-xl-3">
          <StatCard icon="🔔" label="Notificaciones" value={0} hint="sin leer" />
        </div>
      </div>

      {/* ── Links rápidos ── */}
      <div className="row g-3">
        {/* Bot Telegram */}
        <div className="col-12 col-lg-6">
          <div className="card-soft p-4 h-100">
            <h5 className="fw-bold mb-1" style={{ fontSize: 15 }}>
              🤖 Tu Bot de Telegram
            </h5>
            <p className="mb-3" style={{ fontSize: 13, color: "var(--gray-400)" }}>
              {user?.telegramBotLink
                ? "Compartí este link con tus clientes para que reserven vía Telegram."
                : "Todavía no vinculaste tu bot de Telegram."}{" "}
              <Link
                to="/telegram"
                style={{ color: "var(--teal-600, #14b8a6)", textDecoration: "none", fontWeight: 500 }}
              >
                {user?.telegramBotLink ? "Configurar →" : "Vincular ahora →"}
              </Link>
            </p>

            <LinkBox value={user?.telegramBotLink ?? ""} placeholder="Sin configurar — ir a Telegram para vincular" />

            {user?.telegramBotLink && (
              <div className="d-flex align-items-center gap-3 flex-wrap mt-1">
                <a
                  href={user.telegramBotLink}
                  target="_blank"
                  rel="noreferrer"
                  style={{ fontSize: 12, color: "var(--teal-600, #14b8a6)", textDecoration: "none" }}
                >
                  Probar mi bot →
                </a>
                <span
                  style={{
                    display: "inline-flex",
                    alignItems: "center",
                    gap: 5,
                    fontSize: 11,
                    fontWeight: 600,
                    color: "var(--teal-600, #14b8a6)",
                    background: "rgba(20,184,166,.1)",
                    borderRadius: 20,
                    padding: "3px 10px",
                  }}
                >
                  <span
                    style={{
                      width: 6,
                      height: 6,
                      background: "currentColor",
                      borderRadius: "50%",
                      display: "inline-block",
                    }}
                  />
                  Bot activo
                </span>
              </div>
            )}
          </div>
        </div>

        {/* Página pública */}
        <div className="col-12 col-lg-6">
          <div className="card-soft p-4 h-100">
            <h5 className="fw-bold mb-1" style={{ fontSize: 15 }}>
              🌐 Página de Reservas
            </h5>
            <p className="mb-3" style={{ fontSize: 13, color: "var(--gray-400)" }}>
              Link directo a tu catálogo web para compartir en redes sociales o WhatsApp.
            </p>

            <LinkBox value={user?.publicBookingUrl ?? ""} placeholder="Generando tu URL…" />

            {user?.publicBookingUrl && (
              <a
                href={user.publicBookingUrl}
                target="_blank"
                rel="noreferrer"
                style={{ fontSize: 12, color: "var(--teal-600, #14b8a6)", textDecoration: "none" }}
              >
                Ver mi página →
              </a>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
