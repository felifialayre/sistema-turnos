import { Link } from "react-router-dom";

import { MAX_ATTEMPTS, type UseClientLoginFormReturn } from "./hooks/useClientLoginForm";

export default function ClientLoginFormView({
  email, password, touched, showPassword, error, attempts,
  emailValid, passwordValid, blocked, loading, loginQuery,
  setEmail, setPassword, setShowPassword, setAttempts, setError,
  onSubmit,
}: UseClientLoginFormReturn) {
  return (
    <form onSubmit={(e) => void onSubmit(e)} noValidate>
      <h2 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
        Bienvenido de vuelta
      </h2>
      <p style={{ fontSize: 14, color: "var(--gray-400)" }} className="mb-4">
        ¿No tenés cuenta?{" "}
        <Link
          to={`/cliente/registro${loginQuery}`}
          style={{ color: "var(--teal-400)", textDecoration: "none", fontWeight: 500 }}
        >
          Registrate gratis
        </Link>
      </p>

      {error && (
        <div className="alert alert-danger py-2 mb-3" role="alert" style={{ fontSize: 13 }}>
          {error}
        </div>
      )}

      <div className="mb-3">
        <label className="form-label fw-medium" style={{ fontSize: 12 }}>Correo electrónico</label>
        <input
          type="email"
          autoComplete="email"
          className={`form-control ${touched && !emailValid ? "is-invalid" : ""}`}
          placeholder="usuario@mail.com"
          value={email}
          onChange={(e) => { setEmail(e.target.value); setAttempts(0); setError(""); }}
        />
        {touched && !emailValid && <div className="invalid-feedback d-block">Ingresá un email válido.</div>}
      </div>

      <div className="mb-4">
        <label className="form-label fw-medium" style={{ fontSize: 12 }}>Contraseña</label>
        <div className="input-group">
          <input
            type={showPassword ? "text" : "password"}
            autoComplete="current-password"
            className={`form-control ${touched && !passwordValid ? "is-invalid" : ""}`}
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            style={{ borderRight: "none" }}
          />
          <button
            type="button"
            className="btn btn-outline-secondary"
            style={{
              borderColor: touched && !passwordValid ? "var(--bs-danger)" : "var(--gray-200)",
              background: "#fff",
              color: "var(--gray-400)",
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
          <Link to="/cliente/forgot-password" style={{ fontSize: 13, color: "var(--gray-400)", textDecoration: "none" }}>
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
  );
}
