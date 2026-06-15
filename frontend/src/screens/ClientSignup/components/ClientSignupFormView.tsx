import { Link } from "react-router-dom";

import EmailSentNotice from "@/components/EmailSentNotice/EmailSentNotice";

import type { UseClientSignupFormReturn } from "./hooks/useClientSignupForm";

export default function ClientSignupFormView({
  form, touched, showPassword, error, success, loading,
  emailValid, passValid, nombreValid,
  strengthScore, strengthColor, strengthLabel,
  loginQuery, setField, setShowPassword, onSubmit,
}: UseClientSignupFormReturn) {
  if (success) {
    return <EmailSentNotice email={form.email} loginTo={`/cliente/login${loginQuery}`} />;
  }

  return (
    <form onSubmit={(e) => void onSubmit(e)} noValidate>
      <h2 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
        Crear cuenta
      </h2>
      <p style={{ fontSize: 14, color: "var(--gray-400)" }} className="mb-4">
        ¿Ya tenés cuenta?{" "}
        <Link
          to={`/cliente/login${loginQuery}`}
          style={{ color: "var(--teal-400)", textDecoration: "none", fontWeight: 500 }}
        >
          Iniciá sesión
        </Link>
      </p>

      {error && (
        <div className="alert alert-danger py-2 mb-3" role="alert" style={{ fontSize: 13 }}>
          {error}
        </div>
      )}

      <div className="row g-2 mb-3">
        <div className="col-6">
          <label className="form-label fw-medium" style={{ fontSize: 12 }}>Nombre *</label>
          <input
            className={`form-control ${touched && !nombreValid ? "is-invalid" : ""}`}
            placeholder="Ana"
            value={form.nombre}
            onChange={(e) => setField("nombre", e.target.value)}
          />
          {touched && !nombreValid && <div className="invalid-feedback d-block">Ingresá tu nombre.</div>}
        </div>
        <div className="col-6">
          <label className="form-label fw-medium" style={{ fontSize: 12 }}>Apellido</label>
          <input
            className="form-control"
            placeholder="García"
            value={form.apellido}
            onChange={(e) => setField("apellido", e.target.value)}
          />
        </div>
      </div>

      <div className="mb-3">
        <label className="form-label fw-medium" style={{ fontSize: 12 }}>Correo electrónico</label>
        <input
          type="email"
          className={`form-control ${touched && !emailValid ? "is-invalid" : ""}`}
          placeholder="usuario@mail.com"
          value={form.email}
          onChange={(e) => setField("email", e.target.value)}
        />
        {touched && !emailValid && <div className="invalid-feedback d-block">Ingresá un email válido.</div>}
      </div>

      <div className="mb-4">
        <label className="form-label fw-medium" style={{ fontSize: 12 }}>Contraseña</label>
        <div className="input-group">
          <input
            type={showPassword ? "text" : "password"}
            className={`form-control ${touched && !passValid ? "is-invalid" : ""}`}
            placeholder="Mín. 8 caracteres"
            value={form.password}
            onChange={(e) => setField("password", e.target.value)}
            style={{ borderRight: "none" }}
          />
          <button
            type="button"
            className="btn btn-outline-secondary"
            style={{ borderColor: "var(--gray-200)", background: "#fff", color: "var(--gray-400)", borderLeft: "none" }}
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
            <div className="d-flex justify-content-between align-items-center mb-1" style={{ fontSize: 11, color: "var(--gray-400)" }}>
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
        {loading ? "Creando cuenta..." : "Crear cuenta"}
      </button>
    </form>
  );
}
