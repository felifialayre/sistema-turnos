import { Link } from "react-router-dom";

import SplitBranding from "@/components/Branding/SplitBranding";

import type { UseResetPasswordPageReturn } from "./hooks/useResetPasswordPage";

export default function ResetPasswordView({
  token,
  newPassword,
  confirm,
  loading,
  error,
  done,
  loginRoute,
  forgotRoute,
  setNewPassword,
  setConfirm,
  handleSubmit,
}: UseResetPasswordPageReturn) {
  return (
    <div className="container-fluid p-0">
      <div className="row g-0">
        <div className="col-lg-6 d-none d-lg-block">
          <SplitBranding />
        </div>
        <div className="col-12 col-lg-6">
          <div className="split-right">
            <div className="w-100" style={{ maxWidth: 380 }}>
              <h2 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
                {!done ? "Nueva contraseña" : ""}
              </h2>
              {!token ? (
                <div className="text-center mt-4">
                  <p style={{ color: "var(--gray-400)", fontSize: 14 }}>El enlace no es válido.</p>
                  <Link to={forgotRoute} className="btn-teal d-inline-block mt-3">
                    Solicitar nuevo enlace
                  </Link>
                </div>
              ) : !done ? (
                <>
                  <p style={{ fontSize: 14, color: "var(--gray-400)" }} className="mb-4">
                    Ingresá tu nueva contraseña. Debe tener al menos 8 caracteres.
                  </p>
                  <div className="mb-3">
                    <label className="form-label small fw-medium">Nueva contraseña</label>
                    <input
                      type="password"
                      className="form-control"
                      placeholder="Mínimo 8 caracteres"
                      value={newPassword}
                      onChange={(e) => setNewPassword(e.target.value)}
                      autoFocus
                    />
                  </div>
                  <div className="mb-3">
                    <label className="form-label small fw-medium">Confirmar contraseña</label>
                    <input
                      type="password"
                      className="form-control"
                      placeholder="Repetí la contraseña"
                      value={confirm}
                      onChange={(e) => setConfirm(e.target.value)}
                      onKeyDown={(e) => { if (e.key === "Enter") void handleSubmit(); }}
                    />
                  </div>
                  {error && <div className="alert alert-danger py-2 small mb-3">{error}</div>}
                  <button className="btn-teal w-100 mb-3" onClick={() => void handleSubmit()} disabled={loading}>
                    {loading ? "Guardando..." : "Guardar nueva contraseña"}
                  </button>
                  <p className="text-center mb-0">
                    <Link to={loginRoute} style={{ fontSize: 13, color: "var(--gray-400)", textDecoration: "none" }}>
                      ← Volver al inicio de sesión
                    </Link>
                  </p>
                </>
              ) : (
                <div className="text-center mt-4">
                  <div style={{
                    width: 64, height: 64, background: "#e1f5ee", borderRadius: "50%",
                    display: "flex", alignItems: "center", justifyContent: "center",
                    margin: "0 auto 20px",
                  }}>
                    <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="#2a9d8f" strokeWidth="2.5">
                      <polyline points="20 6 9 17 4 12" />
                    </svg>
                  </div>
                  <p style={{ fontSize: 15, fontWeight: 600, color: "var(--navy-900)", marginBottom: 8 }}>
                    ¡Contraseña actualizada!
                  </p>
                  <p style={{ fontSize: 14, color: "var(--gray-400)" }}>
                    Redirigiendo al inicio de sesión...
                  </p>
                </div>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
