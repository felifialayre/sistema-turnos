import { type FormEvent, useEffect, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";

import { useAuth } from "@/models/auth/AuthContext";
import { ApiError } from "@/services/apiClient";
import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

const MAX_ATTEMPTS = 5;

export default function ClientLoginForm() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { user, login, logout, loading } = useAuth();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [touched, setTouched] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [attempts, setAttempts] = useState(0);

  useEffect(() => {
    if (!user || user.role !== "USER") return;
    const next = searchParams.get("next");
    if (next) navigate(next, { replace: true });
    else {
      const provider = readPublicBookingProvider();
      const destination = provider?.slug ? `/p/${provider.slug}` : "/mis-turnos";
      navigate(destination, { replace: true });
    }
  }, [navigate, user, searchParams]);

  const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
  const passwordValid = password.length >= 8;
  const blocked = attempts >= MAX_ATTEMPTS;

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    setError("");
    if (!emailValid || !passwordValid || blocked) return;

    try {
      const loggedUser = await login(email, password);
      if (loggedUser && loggedUser.role === "ADMIN") {
        logout();
        setError("Este email está registrado como prestador. Iniciá sesión en el panel del prestador.");
        return;
      }
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.status === 423) {
          setError("La cuenta se encuentra bloqueada por varios intentos fallidos. Intentá más tarde.");
          setAttempts(MAX_ATTEMPTS);
        } else if (err.status === 401) {
          const match = err.message?.match(/Intento (\d+) de 5/);
          const realAttempts = match ? parseInt(match[1]) : attempts + 1;
          setAttempts(realAttempts);
          if (realAttempts >= MAX_ATTEMPTS) {
            setError("Demasiados intentos fallidos. Esperá unos minutos antes de volver a intentar.");
          } else {
            setError("Email o contraseña incorrectos.");
          }
        } else {
          setError(err.message ?? "Email o contraseña incorrectos.");
        }
      } else {
        setError("Email o contraseña incorrectos.");
      }
    }
  };

  return (
    <form onSubmit={onSubmit} noValidate>
      <h2 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
        Bienvenido de vuelta
      </h2>
      <p style={{ fontSize: 14, color: "var(--gray-400)" }} className="mb-4">
        ¿No tenés cuenta?{" "}
        <Link
          to={`/cliente/registro${searchParams.toString() ? `?${searchParams.toString()}` : ""}`}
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
