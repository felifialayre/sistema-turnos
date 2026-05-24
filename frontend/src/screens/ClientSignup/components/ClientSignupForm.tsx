import { type FormEvent, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";

import EmailSentNotice from "@/components/EmailSentNotice/EmailSentNotice";
import { useAuth } from "@/models/auth/AuthContext";

export default function ClientSignupForm() {
  const [searchParams] = useSearchParams();
  const { signup, loading } = useAuth();
  const [form, setForm] = useState({ nombre: "", apellido: "", email: "", password: "" });
  const [touched, setTouched] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState(false);

  const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email);
  const passValid = form.password.length >= 8;
  const nombreValid = form.nombre.trim().length > 0;

  const calculateStrength = (pass: string) => {
    let score = 0;
    if (!pass) return 0;
    if (pass.length >= 8) score += 25;
    if (pass.match(/[A-Z]/)) score += 25;
    if (pass.match(/[0-9]/)) score += 25;
    if (pass.match(/[^A-Za-z0-9]/)) score += 25;
    return score;
  };

  const strengthScore = calculateStrength(form.password);
  let strengthColor = "var(--gray-200)";
  let strengthLabel = "";
  if (form.password.length > 0) {
    if (strengthScore <= 25) { strengthColor = "var(--error)"; strengthLabel = "Débil"; }
    else if (strengthScore <= 50) { strengthColor = "#f59e0b"; strengthLabel = "Regular"; }
    else if (strengthScore <= 75) { strengthColor = "var(--pt-teal)"; strengthLabel = "Buena"; }
    else { strengthColor = "#0f6e56"; strengthLabel = "Fuerte"; }
  }

  const setField = (key: keyof typeof form, value: string) => setForm((f) => ({ ...f, [key]: value }));

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    setError("");
    if (!emailValid || !passValid || !nombreValid) return;

    try {
      await signup({
        username: form.email,
        password: form.password,
        nombre: form.nombre,
        apellido: form.apellido,
        rubro: "Cliente",
        role: "USER",
      });
      setSuccess(true);
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo crear la cuenta.");
    }
  };

  if (success) {
    const loginQuery = searchParams.toString() ? `?${searchParams.toString()}` : "";
    return <EmailSentNotice email={form.email} loginTo={`/cliente/login${loginQuery}`} />;
  }

  return (
    <form onSubmit={onSubmit} noValidate>
      <h2 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
        Crear cuenta
      </h2>
      <p style={{ fontSize: 14, color: "var(--pt-gray-500)" }} className="mb-4">
        ¿Ya tenés cuenta?{" "}
        <Link
          to={`/cliente/login${searchParams.toString() ? `?${searchParams.toString()}` : ""}`}
          style={{ color: "var(--pt-teal)", textDecoration: "none", fontWeight: 500 }}
        >
          Iniciá sesión
        </Link>
      </p>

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
        <label className="form-label fw-medium" style={{ fontSize: 12 }}>Email</label>
        <input
          type="email"
          className={`form-control ${touched && !emailValid ? "is-invalid" : ""}`}
          placeholder="tu@email.com"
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
            style={{ borderColor: "var(--pt-gray-200)", background: "#fff", color: "var(--pt-gray-600)", borderLeft: "none" }}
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
            <div className="d-flex justify-content-between align-items-center mb-1" style={{ fontSize: 11, color: "var(--pt-gray-500)" }}>
              <span>Seguridad de la contraseña</span>
              <span style={{ color: strengthColor, fontWeight: 600 }}>{strengthLabel}</span>
            </div>
            <div className="progress" style={{ height: 6, backgroundColor: "var(--pt-gray-200)" }}>
              <div
                className="progress-bar"
                role="progressbar"
                style={{
                  width: `${strengthScore}%`,
                  backgroundColor: strengthColor,
                  transition: "width 0.3s ease, background-color 0.3s ease"
                }}
              />
            </div>
          </div>
        )}
      </div>

      {error && (
        <div className="alert alert-danger py-2" role="alert" style={{ fontSize: 13 }}>
          {error}
        </div>
      )}

      <button type="submit" className="pt-btn pt-btn-primary pt-btn-full pt-btn-lg" disabled={loading}>
        {loading ? "Creando cuenta..." : "Crear cuenta y continuar"}
      </button>
    </form>
  );
}
