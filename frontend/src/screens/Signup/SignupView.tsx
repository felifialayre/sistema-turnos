import { Alert } from "react-bootstrap";
import { Link } from "react-router-dom";

import SplitBranding from "@/components/Branding/SplitBranding";
import EmailSentNotice from "@/components/EmailSentNotice/EmailSentNotice";

import { RUBROS, type UseSignupPageReturn } from "./hooks/useSignupPage";

export default function SignupView({
  form,
  touched,
  error,
  success,
  showPassword,
  setShowPassword,
  strengthScore,
  strengthColor,
  strengthLabel,
  emailValid,
  passValid,
  nombreValid,
  rubroValid,
  loading,
  setField,
  onSubmit,
}: UseSignupPageReturn) {
  if (success) {
    return (
      <div className="container-fluid p-0">
        <div className="row g-0">
          <div className="col-lg-6 d-none d-lg-block">
            <SplitBranding />
          </div>
          <div className="col-12 col-lg-6">
            <div className="split-right">
              <EmailSentNotice email={form.email} loginTo="/login" />
            </div>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="container-fluid p-0">
      <div className="row g-0">
        <div className="col-lg-6 d-none d-lg-block">
          <SplitBranding />
        </div>
        <div className="col-12 col-lg-6">
          <div className="split-right">
            <form className="w-100" style={{ maxWidth: 420 }} onSubmit={(e) => void onSubmit(e)} noValidate>
              <h2 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
                Creá tu cuenta
              </h2>
              <p style={{ fontSize: 14, color: "var(--gray-400)" }} className="mb-4">
                ¿Ya tenés una?{" "}
                <Link to="/login" style={{ color: "var(--teal-400)", textDecoration: "none", fontWeight: 500 }}>
                  Iniciá sesión
                </Link>
              </p>

              {error && (
                <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
                  {error}
                </Alert>
              )}

              <div className="mb-3">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Nombre</label>
                <input
                  className={`form-control ${touched && !nombreValid ? "is-invalid" : ""}`}
                  value={form.nombre}
                  onChange={(e) => setField("nombre", e.target.value)}
                  placeholder="Juan Pérez"
                />
                {touched && !nombreValid && <div className="invalid-feedback d-block">Ingresá tu nombre.</div>}
              </div>

              <div className="mb-3">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Rubro</label>
                <select
                  className={`form-select ${touched && !rubroValid ? "is-invalid" : ""}`}
                  value={form.rubro}
                  onChange={(e) => setField("rubro", e.target.value)}
                >
                  <option value="">Seleccioná un rubro…</option>
                  {RUBROS.map((r) => <option key={r} value={r}>{r}</option>)}
                </select>
                {touched && !rubroValid && <div className="invalid-feedback d-block">Elegí un rubro.</div>}
              </div>

              <div className="mb-3">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Correo electrónico</label>
                <input
                  type="email"
                  className={`form-control ${touched && !emailValid ? "is-invalid" : ""}`}
                  value={form.email}
                  onChange={(e) => setField("email", e.target.value)}
                  placeholder="usuario@mail.com"
                />
                {touched && !emailValid && <div className="invalid-feedback d-block">Ingresá un email válido.</div>}
              </div>

              <div className="mb-4">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Contraseña</label>
                <div className="input-group">
                  <input
                    type={showPassword ? "text" : "password"}
                    className={`form-control ${touched && !passValid ? "is-invalid" : ""}`}
                    value={form.password}
                    onChange={(e) => setField("password", e.target.value)}
                    style={{ borderRight: "none" }}
                  />
                  <button
                    type="button"
                    className="btn btn-outline-secondary"
                    style={{
                      borderColor: touched && !passValid ? "var(--error)" : "var(--gray-200)",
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
                {touched && !passValid && (
                  <div className="text-danger mt-1" style={{ fontSize: "0.875em" }}>
                    La contraseña debe tener al menos 8 caracteres.
                  </div>
                )}
                {form.password.length > 0 && (
                  <div className="mt-2">
                    <div className="d-flex justify-content-between align-items-center mb-1" style={{ fontSize: 11, color: "var(--gray-600)" }}>
                      <span>Seguridad de la contraseña</span>
                      <span style={{ color: strengthColor, fontWeight: 600 }}>{strengthLabel}</span>
                    </div>
                    <div className="progress" style={{ height: 6, backgroundColor: "var(--gray-200)" }}>
                      <div
                        className="progress-bar"
                        role="progressbar"
                        style={{ width: `${strengthScore}%`, backgroundColor: strengthColor, transition: "width 0.3s ease, background-color 0.3s ease" }}
                      />
                    </div>
                  </div>
                )}
              </div>

              <button type="submit" className="btn-teal w-100" disabled={loading}>
                {loading ? "Creando cuenta…" : "Crear cuenta"}
              </button>
            </form>
          </div>
        </div>
      </div>
    </div>
  );
}
