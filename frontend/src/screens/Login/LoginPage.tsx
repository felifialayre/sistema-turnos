import { type FormEvent, useState } from "react";
import { Alert } from "react-bootstrap";
import { Link, useNavigate } from "react-router-dom";
import { api } from "@/services/apiClient";
import { LS_ONBOARDING_DONE } from "@/config";

import SplitBranding from "@/components/Branding/SplitBranding";
import { useAuth } from "@/models/auth/AuthContext";
import { ApiError } from "@/services/apiClient";

const MAX_ATTEMPTS = 5;

export default function LoginPage() {
  const { login, logout, loading } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [touched, setTouched] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [attempts, setAttempts] = useState(0);
  const [unconfirmedEmail, setUnconfirmedEmail] = useState<string | null>(null);
  const [resendState, setResendState] = useState<"idle" | "sending" | "sent">("idle");
  const [showPassword, setShowPassword] = useState(false);

  const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
  const passwordValid = password.length >= 8;
  const blocked = attempts >= MAX_ATTEMPTS;

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    setError(null);
    if (!emailValid || !passwordValid || blocked) return;

    try {
      const loggedUser = await login(email.trim(), password);
      if (loggedUser && loggedUser.role === "USER") {
        logout();
        setError("Este email está registrado como cliente. Iniciá sesión en la página de tu prestador.");
        return;
      }
      api.get<{ nombreLocal: string | null }>("/profile")
        .then((p) => {
          navigate(p.nombreLocal || localStorage.getItem(LS_ONBOARDING_DONE) ? "/" : "/onboarding", { replace: true });
        })
        .catch(() => navigate("/", { replace: true }));
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.status === 423) {
          setError("La cuenta se encuentra bloqueada por varios intentos fallidos. Intente más tarde.");
          setAttempts(MAX_ATTEMPTS);
        } else if (err.status === 403) {
          setUnconfirmedEmail(email);
          setError("Tu cuenta aún no fue confirmada. Revisá tu email o reenviá el link de confirmación.");
        } else if (err.status === 401) {
          const match = err.message?.match(/Intento (\d+) de 5/);
          const realAttempts = match ? parseInt(match[1]) : attempts + 1;
          setAttempts(realAttempts);
          if (realAttempts >= MAX_ATTEMPTS) {
            setError("Demasiados intentos fallidos. Esperá unos minutos antes de volver a intentar.");
          } else if (err.message?.includes("al menos 8 caracteres")) {
            setError("La contraseña debe tener al menos 8 caracteres.");
          } else {
            setError("Email o contraseña incorrectos.");
          }
        } else if (err.status === 0) {
          setError("No se pudo conectar con el servidor. Verificá que el backend esté corriendo en localhost:8080.");
        } else {
          setError(err.message ?? "Email o contraseña incorrectos.");
        }
      } else {
        setError("Email o contraseña incorrectos.");
      }
    }
  };

  const handleResend = async () => {
    if (!unconfirmedEmail) return;
    setResendState("sending");
    try {
      await api.post("/users/resend-confirmation", { email: unconfirmedEmail }, { auth: false });
      setResendState("sent");
    } catch {
      setResendState("idle");
      setError("No se pudo reenviar el email. Intentá de nuevo en unos minutos.");
    }
  };

  return (
    <div className="container-fluid p-0">
      <div className="row g-0">
        <div className="col-lg-6 d-none d-lg-block">
          <SplitBranding />
        </div>
        <div className="col-12 col-lg-6">
          <div className="split-right">
            <form className="w-100" style={{ maxWidth: 380 }} onSubmit={onSubmit} noValidate>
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
                      onClick={handleResend}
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
                  onChange={(event) => { setEmail(event.target.value); setAttempts(0); setError(null); }}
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
                    onChange={(event) => { setPassword(event.target.value); setAttempts(0); setError(null); }}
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
                      borderLeft: "none"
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
