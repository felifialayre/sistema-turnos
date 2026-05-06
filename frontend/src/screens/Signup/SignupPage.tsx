import { type FormEvent, useState } from "react";
import { Alert } from "react-bootstrap";
import { Link } from "react-router-dom";

import SplitBranding from "@/components/Branding/SplitBranding";
import { useAuth } from "@/models/auth/AuthContext";
import { ApiError } from "@/services/apiClient";

const RUBROS = ["Peluquería", "Barbería", "Estética", "Médico", "Kinesiología", "Manicura", "Otro"];

export default function SignupPage() {
  const { signup, loading } = useAuth();
  const [form, setForm] = useState({ nombre: "", email: "", rubro: "", password: "" });
  const [touched, setTouched] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);

  const [showPassword, setShowPassword] = useState(false);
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
    else if (strengthScore <= 75) { strengthColor = "var(--teal-400)"; strengthLabel = "Buena"; }
    else { strengthColor = "var(--teal-600)"; strengthLabel = "Fuerte"; }
  }

  const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email);
  const passValid = form.password.length >= 8;
  const nombreValid = form.nombre.trim().length > 0;
  const rubroValid = !!form.rubro;
  const formValid = emailValid && passValid && nombreValid && rubroValid;

  const set = (k: keyof typeof form, v: string) => setForm((f) => ({ ...f, [k]: v }));

  const onSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setTouched(true);
    setError(null);
    if (!formValid) return;
    try {
      await signup({
        username: form.email.trim(),
        password: form.password,
        nombre: form.nombre.trim(),
        rubro: form.rubro,
        role: "ADMIN",
      });
      // Registro exitoso: mostramos la pantalla de "revisá tu mail"
      setSuccess(true);
    } catch (err) {
      if (err instanceof ApiError && err.status === 400) setError("Ya existe una cuenta con ese email.");
      else if (err instanceof ApiError && err.status === 0) setError("No se pudo conectar con el servidor.");
      else setError(err instanceof Error ? err.message : "Error al registrarse.");
    }
  };

  // Pantalla post-registro: el usuario debe confirmar el mail
  if (success) {
    return (
      <div className="container-fluid p-0">
        <div className="row g-0">
          <div className="col-lg-6 d-none d-lg-block">
            <SplitBranding />
          </div>
          <div className="col-12 col-lg-6">
            <div className="split-right">
              <div className="w-100 text-center" style={{ maxWidth: 420 }}>
                <div style={{ fontSize: 56, marginBottom: 16 }}>📬</div>
                <h2 style={{ fontSize: 24, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-2">
                  Revisá tu email
                </h2>
                <p style={{ fontSize: 14, color: "var(--gray-400)", lineHeight: 1.6 }} className="mb-4">
                  Te enviamos un mail a <strong>{form.email}</strong> con un link para confirmar tu cuenta. Hacé clic en
                  el botón del mail para activarla.
                </p>
                <p style={{ fontSize: 13, color: "var(--gray-400)" }}>
                  ¿Ya confirmaste?{" "}
                  <Link to="/login" style={{ color: "var(--teal-400)", textDecoration: "none", fontWeight: 500 }}>
                    Iniciá sesión
                  </Link>
                </p>
              </div>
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
            <form className="w-100" style={{ maxWidth: 420 }} onSubmit={onSubmit} noValidate>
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
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                  Nombre
                </label>
                <input
                  className={`form-control ${touched && !nombreValid ? "is-invalid" : ""}`}
                  value={form.nombre}
                  onChange={(e) => set("nombre", e.target.value)}
                  placeholder="Juan Pérez"
                />
                {touched && !nombreValid && <div className="invalid-feedback d-block">Ingresá tu nombre.</div>}
              </div>

              <div className="mb-3">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                  Rubro
                </label>
                <select
                  className={`form-select ${touched && !rubroValid ? "is-invalid" : ""}`}
                  value={form.rubro}
                  onChange={(e) => set("rubro", e.target.value)}
                >
                  <option value="">Seleccioná un rubro…</option>
                  {RUBROS.map((r) => (
                    <option key={r} value={r}>
                      {r}
                    </option>
                  ))}
                </select>
                {touched && !rubroValid && <div className="invalid-feedback d-block">Elegí un rubro.</div>}
              </div>

              <div className="mb-3">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                  Correo electrónico
                </label>
                <input
                  type="email"
                  className={`form-control ${touched && !emailValid ? "is-invalid" : ""}`}
                  value={form.email}
                  onChange={(e) => set("email", e.target.value)}
                  placeholder="usuario@mail.com"
                />
                {touched && !emailValid && <div className="invalid-feedback d-block">Ingresá un email válido.</div>}
              </div>

              <div className="mb-4">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                  Contraseña
                </label>
                <div className="input-group">
                  <input
                    type={showPassword ? "text" : "password"}
                    className={`form-control ${touched && !passValid ? "is-invalid" : ""}`}
                    value={form.password}
                    onChange={(e) => set("password", e.target.value)}
                    style={{ borderRight: "none" }}
                  />
                  <button
                    type="button"
                    className="btn btn-outline-secondary"
                    style={{ 
                      borderColor: touched && !passValid ? "var(--error)" : "var(--gray-200)", 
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

                {touched && !passValid && (
                  <div className="text-danger mt-1" style={{ fontSize: "0.875em" }}>La contraseña debe tener al menos 8 caracteres.</div>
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

              <button type="submit" className="btn-teal" disabled={loading}>
                {loading ? "Creando cuenta…" : "Crear cuenta"}
              </button>
            </form>
          </div>
        </div>
      </div>
    </div>
  );
}
