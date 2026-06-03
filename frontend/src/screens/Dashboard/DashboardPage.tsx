import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";

import { EmployeeToggleModal } from "@/components/EmployeesComponents/EmployeeToggleModal";
import { useAuth } from "@/models/auth/AuthContext";
import { ApiError, api } from "@/services/apiClient";
import { employeesApi } from "@/services/employeesApi";
import { servicesApi } from "@/services/servicesApi";
import type { Employee, EmployeeAvailabilityImpact, Service } from "@/services/types";

function copyToClipboard(text: string, onCopied: () => void) {
  navigator.clipboard
    .writeText(text)
    .then(onCopied)
    .catch(() => onCopied());
}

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
        style={{ fontSize: 13, backgroundColor: "#f8f9fa", fontWeight: 400 }}
      />
      <button
        onClick={handleCopy}
        disabled={!value}
        className="btn border-0 px-3 fw-bold text-dark"
        style={{ fontSize: 12, backgroundColor: "#f8f9fa", borderLeft: "1px solid #eee", opacity: 0.8 }}
      >
        {copied ? "✓ Copiado" : "Copiar"}
      </button>
    </div>
  );
}

export default function DashboardPage() {
  const { user, updateHasEmployees } = useAuth();
  const [perfilIncompleto, setPerfilIncompleto] = useState(false);

  useEffect(() => {
    api
      .get<{ nombreLocal: string | null }>("/profile")
      .then((p) => setPerfilIncompleto(!p.nombreLocal))
      .catch(() => {});
  }, []);

  const [searchParams, setSearchParams] = useSearchParams();
  const [showVerified, setShowVerified] = useState(false);
  const [showSetup, setShowSetup] = useState<"done" | "skip" | null>(null);
  const [services, setServices] = useState<Service[]>([]);
  const [totalServices, setTotalServices] = useState(0);
  const [providerProfile, setProviderProfile] = useState<Employee | null>(null);
  const [providerProfileLoading, setProviderProfileLoading] = useState(false);
  const [providerProfileError, setProviderProfileError] = useState<string | null>(null);
  const [showToggleModal, setShowToggleModal] = useState(false);
  const [toggleImpact, setToggleImpact] = useState<EmployeeAvailabilityImpact | null>(null);
  const [checkingToggle, setCheckingToggle] = useState(false);

  useEffect(() => {
    if (searchParams.get("verified") === "true") {
      setShowVerified(true);
      setSearchParams({}, { replace: true });
    }
    const setup = searchParams.get("setup");
    if (setup === "done" || setup === "skip") {
      setShowSetup(setup);
      setSearchParams({}, { replace: true });
    }
  }, [searchParams, setSearchParams]);

  useEffect(() => {
    servicesApi
      .list(0, 1000)
      .then((response) => {
        setServices(response.content);
        setTotalServices(response.totalElements);
      })
      .catch(() => {
        setServices([]);
        setTotalServices(0);
      });
  }, []);

  useEffect(() => {
    let mounted = true;

    employeesApi
      .providerProfile()
      .then((profile) => {
        if (!mounted) return;
        setProviderProfile(profile);
        if (profile.active) updateHasEmployees?.(true);
      })
      .catch((err) => {
        if (!mounted) return;
        if (err instanceof ApiError && err.status === 404) {
          setProviderProfile(null);
        }
      });

    return () => {
      mounted = false;
    };
  }, []);

  const activeServices = services.filter((service) => service.active).length;

  const toggleProviderProfile = async () => {
    setProviderProfileError(null);

    if (!providerProfile?.active) {
      setProviderProfileLoading(true);
      try {
        const updated = await employeesApi.activateProviderProfile();
        setProviderProfile(updated);
        updateHasEmployees?.(true);
      } catch (err) {
        setProviderProfileError(err instanceof Error ? err.message : "No se pudo actualizar tu perfil de atención.");
      } finally {
        setProviderProfileLoading(false);
      }
    } else {
      setShowToggleModal(true);
      setCheckingToggle(true);
      try {
        const impact = await employeesApi.deactivationImpact(String(providerProfile.id));
        setToggleImpact(impact);
      } catch {
        setProviderProfileError("Error al consultar impacto de desactivación.");
        setShowToggleModal(false);
      } finally {
        setCheckingToggle(false);
      }
    }
  };

  const confirmToggleProviderProfile = async () => {
    setProviderProfileLoading(true);
    setProviderProfileError(null);
    try {
      const updated = await employeesApi.deactivateProviderProfile();
      setProviderProfile(updated);
      setShowToggleModal(false);
      setToggleImpact(null);
    } catch (err) {
      setProviderProfileError(err instanceof Error ? err.message : "No se pudo actualizar tu perfil de atención.");
    } finally {
      setProviderProfileLoading(false);
    }
  };

  return (
    <div className="container-fluid p-0">
      {/* Verified account toast */}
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
            borderLeft: "4px solid #14b8a6",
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
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#14b8a6" strokeWidth="2.5">
              <polyline points="20 6 9 17 4 12" />
            </svg>
          </div>
          <div style={{ flexGrow: 1 }}>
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

      {/* Setup toast */}
      {showSetup && (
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
            borderLeft: "4px solid #14b8a6",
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
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#14b8a6" strokeWidth="2.5">
              <polyline points="20 6 9 17 4 12" />
            </svg>
          </div>
          <div style={{ flexGrow: 1 }}>
            {showSetup === "done" ? (
              <>
                <div style={{ fontSize: 14, fontWeight: 600, color: "var(--navy-900)" }}>¡Local configurado!</div>
                <div style={{ fontSize: 13, color: "var(--gray-400)", marginTop: 2 }}>
                  Tu perfil está listo. Ya podés empezar a recibir turnos.
                </div>
              </>
            ) : (
              <>
                <div style={{ fontSize: 14, fontWeight: 600, color: "var(--navy-900)" }}>¡Bienvenido/a!</div>
                <div style={{ fontSize: 13, color: "var(--gray-400)", marginTop: 2 }}>
                  Podés completar el perfil de tu local cuando quieras desde Mi perfil.
                </div>
              </>
            )}
          </div>
          <button
            onClick={() => setShowSetup(null)}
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

      {/* Header */}
      <div className="d-flex flex-wrap align-items-end justify-content-between mb-4 gap-2">
        <div>
          <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1 text-dark">
            Dashboard
          </h1>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            Rubro: <span className="chip">{user?.rubro}</span>
          </p>
        </div>
      </div>

      {/* Stats */}
      <div className="row g-3 mb-4">
        <div className="col-6 col-xl-3">
          <StatCard icon="🛎️" label="Servicios activos" value={activeServices} hint={`${totalServices} en total`} />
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

      {/* Quick links */}
      <div className="row g-3 mb-4">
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
                  style={{ fontSize: 12, color: "var(--teal-600, #14b8a6)", textDecoration: "none", fontWeight: 700 }}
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

        <div className="col-12 col-lg-6">
          <div className="card-soft p-4 h-100">
            <h5 className="fw-bold mb-1" style={{ fontSize: 15 }}>
              🌐 Página de Reservas
            </h5>
            <p className="mb-3" style={{ fontSize: 13, color: "var(--gray-400)" }}>
              Link directo a tu catálogo web para compartir en redes sociales o WhatsApp.
            </p>
            {perfilIncompleto ? (
              <div
                style={{
                  background: "var(--gray-50)",
                  border: "1.5px dashed var(--gray-200)",
                  borderRadius: 8,
                  padding: "14px 16px",
                  fontSize: 13,
                  color: "var(--gray-400)",
                  display: "flex",
                  alignItems: "center",
                  gap: 8,
                }}
              >
                🔒 El link se genera cuando completás el perfil de tu local.{" "}
                <a href="/perfil" style={{ color: "var(--teal-400)", fontWeight: 600, textDecoration: "none" }}>
                  Completar perfil →
                </a>
              </div>
            ) : (
              <>
                <LinkBox value={user?.publicBookingUrl ?? ""} placeholder="Generando tu URL…" />
                {user?.publicBookingUrl && (
                  <a
                    href={user.publicBookingUrl}
                    target="_blank"
                    rel="noreferrer"
                    style={{ fontSize: 12, color: "var(--teal-600, #14b8a6)", textDecoration: "none", fontWeight: 700 }}
                  >
                    Ver mi página →
                  </a>
                )}
              </>
            )}
          </div>
        </div>
      </div>

      <div className="row g-3">
        {user?.hasEmployees && (
          <div className="col-12">
            <div className="card-soft p-4 mb-3 border-0 shadow-sm">
              <h5 className="fw-bold mb-1" style={{ fontSize: 15 }}>
                Tu equipo
              </h5>
              <p className="mb-3" style={{ fontSize: 13, color: "var(--gray-400)" }}>
                Tenés profesionales a cargo. Gestioná sus agendas y permisos.
              </p>
              <Link to="/empleados" className="btn btn-outline-teal btn-sm fw-bold px-3">
                Ver equipo
              </Link>
            </div>
          </div>
        )}

        <div className="col-12">
          <div className="card-soft p-4 border-0 shadow-sm">
            <h5 className="fw-bold mb-1" style={{ fontSize: 15 }}>
              Configuración rápida
            </h5>

            {providerProfileError && (
              <div className="alert alert-danger py-2 mt-3 mb-0" style={{ fontSize: 13 }}>
                {providerProfileError}
              </div>
            )}

            <div className="form-check form-switch mt-3 d-flex align-items-center gap-2 ps-0">
              <input
                className="form-check-input ms-0"
                type="checkbox"
                role="switch"
                id="providerProfileSwitch"
                checked={providerProfile?.active || false}
                onChange={toggleProviderProfile}
                disabled={providerProfileLoading}
                style={{ width: "40px", height: "20px", cursor: providerProfileLoading ? "not-allowed" : "pointer" }}
              />
              <label
                className="form-check-label fw-medium ps-1"
                htmlFor="providerProfileSwitch"
                style={{ fontSize: 14, cursor: "pointer" }}
              >
                Yo también atiendo turnos
              </label>
            </div>
            <p className="text-muted mb-0 mt-2" style={{ fontSize: 12 }}>
              Activá esto para aparecer como profesional, asignarte servicios y configurar tu disponibilidad.
            </p>

            <div className="form-check form-switch mt-3 d-flex align-items-center gap-2 ps-0">
              <input
                className="form-check-input ms-0"
                type="checkbox"
                role="switch"
                id="employeeSwitch"
                checked={providerProfile?.active || user?.hasEmployees || false}
                onChange={(event) => updateHasEmployees?.(event.target.checked)}
                disabled={providerProfile?.active}
                style={{ width: "40px", height: "20px", cursor: providerProfile?.active ? "not-allowed" : "pointer" }}
              />
              <label
                className="form-check-label fw-medium ps-1"
                htmlFor="employeeSwitch"
                style={{ fontSize: 14, cursor: "pointer" }}
              >
                Gestionar personas que atienden
              </label>
            </div>
            <p className="text-muted mb-0 mt-2" style={{ fontSize: 12 }}>
              Incluye tu perfil si atendés vos y otras personas si las cargás.
            </p>
          </div>
        </div>
      </div>
      {showToggleModal && providerProfile && (
        <EmployeeToggleModal
          employee={providerProfile}
          impact={toggleImpact}
          checking={checkingToggle}
          loading={providerProfileLoading}
          onConfirm={confirmToggleProviderProfile}
          onClose={() => {
            setShowToggleModal(false);
            setToggleImpact(null);
          }}
        />
      )}
    </div>
  );
}
