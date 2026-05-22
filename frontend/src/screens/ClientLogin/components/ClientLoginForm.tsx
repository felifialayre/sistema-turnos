import { type FormEvent, useEffect, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";

import { useAuth } from "@/models/auth/AuthContext";

export default function ClientLoginForm() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { user, login, logout, loading } = useAuth();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [touched, setTouched] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!user || user.role !== "USER") return;
    const next = searchParams.get("next");
    if (next) navigate(next, { replace: true });
    else navigate("/mis-turnos", { replace: true });
  }, [navigate, user, searchParams]);

  useEffect(() => {
    if (searchParams.get("registered") === "1") {
      setError("Cuenta creada. Revisá tu email para confirmar el acceso.");
    }
  }, [searchParams]);

  const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
  const passwordValid = password.length >= 8;

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    setError("");
    if (!emailValid || !passwordValid) return;

    try {
      const loggedUser = await login(email, password);
      if (loggedUser && loggedUser.role === "ADMIN") {
        logout();
        setError("Este email está registrado como prestador. Iniciá sesión en el panel del prestador.");
        return;
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo iniciar sesión.");
    }
  };

  return (
    <form onSubmit={onSubmit} noValidate>
      <h2 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
        Bienvenido de nuevo
      </h2>
      <p style={{ fontSize: 14, color: "var(--pt-gray-500)" }} className="mb-4">
        ¿No tenés cuenta?{" "}
        <Link
          to={`/cliente/registro${searchParams.toString() ? `?${searchParams.toString()}` : ""}`}
          style={{ color: "var(--pt-teal)", textDecoration: "none", fontWeight: 500 }}
        >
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

      {error && (
        <div className="alert alert-danger py-2" role="alert" style={{ fontSize: 13 }}>
          {error}
        </div>
      )}

      <button type="submit" className="pt-btn pt-btn-primary pt-btn-full pt-btn-lg" disabled={loading}>
        {loading ? "Ingresando..." : "Iniciar sesión"}
      </button>
    </form>
  );
}
