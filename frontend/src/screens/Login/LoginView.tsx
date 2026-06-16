import { Alert } from "react-bootstrap";
import { Link } from "react-router-dom";

import SplitBranding from "@/components/Branding/SplitBranding";

import { MAX_ATTEMPTS, type UseLoginPageReturn } from "./hooks/useLoginPage";

export default function LoginView({
  email,
  password,
  touched,
  error,
  attempts,
  unconfirmedEmail,
  resendState,
  showPassword,
  setShowPassword,
  emailValid,
  passwordValid,
  blocked,
  loading,
  onSubmit,
  handleResend,
  handleEmailChange,
  handlePasswordChange,
}: UseLoginPageReturn) {
  return (
    <div className="container-fluid p-0">
      <div className="row g-0">
        <div className="col-lg-6 d-none d-lg-block">
          <SplitBranding />
        </div>
        <div className="col-12 col-lg-6">
          <div className="split-right">
            <form className="w-100" style={{ maxWidth: 380 }} onSubmit={(e) => void onSubmit(e)} noValidate>
              <h2 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
                Bienvenido de vuelta
              </h2>
              <p style={{ fontSize: 14, color: "var(--gray-400)" }} className="mb-4">
                ¿No tenés cuenta?{" "}
                <Link to="/signup" style={{ color: "var(--teal-400)", textDecoration: "none", fontWeight: 500 }}>
                  Registrate gratis
                </Link>
              </p>

              {error && (
                <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
                  {error}
                </Alert>
              )}
              {unconfirmedEmail && (
                <div className="mb-3 text-center">
                  {resendState === "sent" ? (
                    <p style={{ fontSize: 13, color: "var(--teal-400)" }}>
                      ✓ Email reenviado. Revisá tu bandeja de entrada.
                    </p>
                  ) : (
                    <button
                      type="button"
                      className="btn btn-link p-0"
                      style={{ fontSize: 13, color: "var(--teal-400)" }}
                      onClick={() => void handleResend()}
                      disabled={resendState === "sending"}
                    >
                      {resendState === "sending" ? "Enviando..." : "Reenviar email de confirmación"}
                    </button>
                  )}
                </div>
              )}

              <div className="mb-3">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                  Correo electrónico
                </label>
                <input
                  type="email"
                  autoComplete="email"
                  className={`form-control ${touched && !emailValid ? "is-invalid" : ""}`}
                  placeholder="usuario@mail.com"
                  value={email}
                  onChange={(e) => handleEmailChange(e.target.value)}
                  required
                />
                {touched && !emailValid && (
                  <div className="invalid-feedback d-block">Ingresá un email válido.</div>
                )}
              </div>

              <div className="mb-4">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                  Contraseña
                </label>
                <div className="input-group">
                  <input
                    type={showPassword ? "text" : "password"}
                    autoComplete="current-password"
                    className={`form-control ${touched && !passwordValid ? "is-invalid" : ""}`}
                    value={password}
                    onChange={(e) => handlePasswordChange(e.target.value)}
                    required
                    style={{ borderRight: "none" }}
                  />
                  <button
                    type="button"
                    className="btn btn-outline-secondary"
                    style={{
                      borderColor: touched && !passwordValid ? "var(--bs-danger)" : "var(--gray-200)",
                      background: "#fff",
                      color: "var(--gray-600)",
                      borderLeft: "none",
                    }}
                    onClick={() => setShowPassword(!showPassword)}
                    tabIndex={-1}
                  >
                    {showPassword ? "Ocultar" : "Mostrar"}
                  </button>
                </div>
                {touched && !passwordValid && (
                  <div className="text-danger mt-1" style={{ fontSize: "0.875em" }}>
                    La contraseña debe tener al menos 8 caracteres.
                  </div>
                )}
                <div className="text-end mt-1">
                  <Link to="/forgot-password" style={{ fontSize: 13, color: "var(--gray-400)", textDecoration: "none" }}>
                    ¿Olvidaste tu contraseña?
                  </Link>
                </div>
              </div>

              <button type="submit" className="btn-teal w-100" disabled={loading || blocked}>
                {loading ? "Ingresando…" : "Iniciar sesión"}
              </button>

              {attempts > 0 && !blocked && (
                <p className="mt-3 mb-0" style={{ fontSize: 12, color: "var(--gray-400)" }}>
                  Intentos fallidos: {attempts}/{MAX_ATTEMPTS}
                </p>
              )}
            </form>
          </div>
        </div>
      </div>
    </div>
  );
}
