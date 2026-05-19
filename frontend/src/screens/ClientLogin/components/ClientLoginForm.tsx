import { type FormEvent, useState } from "react";
import { Link, useNavigate } from "react-router-dom";

export default function ClientLoginForm() {
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [touched, setTouched] = useState(false);
  const [showPassword, setShowPassword] = useState(false);

  const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
  const passwordValid = password.length >= 8;

  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    if (!emailValid || !passwordValid) return;
    navigate("/reservar");
  };

  return (
    <form onSubmit={onSubmit} noValidate>
      <h2 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
        Bienvenido de nuevo
      </h2>
      <p style={{ fontSize: 14, color: "var(--pt-gray-500)" }} className="mb-4">
        ¿No tenés cuenta?{" "}
        <Link to="/crear-cuenta" style={{ color: "var(--pt-teal)", textDecoration: "none", fontWeight: 500 }}>
          Registrate gratis
        </Link>
      </p>

      <div className="mb-3">
        <label className="form-label fw-medium" style={{ fontSize: 12 }}>Email</label>
        <input
          type="email"
          autoComplete="email"
          className={`form-control ${touched && !emailValid ? "is-invalid" : ""}`}
          placeholder="tu@email.com"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
        />
        {touched && !emailValid && <div className="invalid-feedback d-block">Ingresá un email válido.</div>}
      </div>

      <div className="mb-2">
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
              borderColor: touched && !passwordValid ? "var(--bs-danger)" : "var(--pt-gray-200)",
              background: "#fff",
              color: "var(--pt-gray-600)",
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
      </div>

      <div style={{ textAlign: "right", marginBottom: 24 }}>
        <a href="#" style={{ fontSize: 13, color: "var(--pt-teal)", textDecoration: "none" }}>
          ¿Olvidaste tu contraseña?
        </a>
      </div>

      <button type="submit" className="pt-btn pt-btn-primary pt-btn-full pt-btn-lg">
        Iniciar sesión
      </button>
    </form>
  );
}
