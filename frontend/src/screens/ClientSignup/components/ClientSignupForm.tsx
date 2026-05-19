import { type FormEvent, useState } from "react";
import { Link, useNavigate } from "react-router-dom";

export default function ClientSignupForm() {
  const navigate = useNavigate();
  const [form, setForm] = useState({ nombre: "", apellido: "", email: "", telefono: "", password: "", confirmPassword: "" });
  const [touched, setTouched] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirm, setShowConfirm] = useState(false);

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
  let strengthColor = "var(--pt-gray-200)";
  let strengthLabel = "";
  if (form.password.length > 0) {
    if (strengthScore <= 25) { strengthColor = "#dc3545"; strengthLabel = "Débil"; }
    else if (strengthScore <= 50) { strengthColor = "#f59e0b"; strengthLabel = "Regular"; }
    else if (strengthScore <= 75) { strengthColor = "var(--pt-teal)"; strengthLabel = "Buena"; }
    else { strengthColor = "var(--pt-teal-dark)"; strengthLabel = "Fuerte"; }
  }

  const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email);
  const passValid = form.password.length >= 8;
  const nombreValid = form.nombre.trim().length > 0;
  const confirmValid = form.password === form.confirmPassword;

  const setField = (key: keyof typeof form, value: string) =>
    setForm((f) => ({ ...f, [key]: value }));

  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    if (!emailValid || !passValid || !nombreValid || !confirmValid) return;
    navigate("/reservar");
  };

  return (
    <form onSubmit={onSubmit} noValidate>
      <h2 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
        Crear cuenta
      </h2>
      <p style={{ fontSize: 14, color: "var(--pt-gray-500)" }} className="mb-4">
        ¿Ya tenés cuenta?{" "}
        <Link to="/ingresar" style={{ color: "var(--pt-teal)", textDecoration: "none", fontWeight: 500 }}>
          Iniciá sesión
        </Link>
      </p>

      <div className="row g-3 mb-3">
        <div className="col-6">
          <label className="form-label fw-medium" style={{ fontSize: 12 }}>Nombre</label>
          <input
            className={`form-control ${touched && !nombreValid ? "is-invalid" : ""}`}
            placeholder="Ana"
            value={form.nombre}
            onChange={(e) => setField("nombre", e.target.value)}
          />
          {touched && !nombreValid && <div className="invalid-feedback d-block">Requerido.</div>}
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

      <div className="mb-3">
        <label className="form-label fw-medium" style={{ fontSize: 12 }}>
          Teléfono <span style={{ fontWeight: 400, color: "var(--pt-gray-400)" }}>(opcional)</span>
        </label>
        <input
          type="tel"
          className="form-control"
          placeholder="+54 11 xxxx xxxx"
          value={form.telefono}
          onChange={(e) => setField("telefono", e.target.value)}
        />
      </div>

      <div className="mb-3">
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
          <div className="text-danger mt-1" style={{ fontSize: "0.875em" }}>Mínimo 8 caracteres.</div>
        )}
        {form.password.length > 0 && (
          <div className="mt-2">
            <div className="d-flex justify-content-between mb-1" style={{ fontSize: 11, color: "var(--pt-gray-600)" }}>
              <span>Seguridad</span>
              <span style={{ color: strengthColor, fontWeight: 600 }}>{strengthLabel}</span>
            </div>
            <div className="progress" style={{ height: 6, backgroundColor: "var(--pt-gray-200)" }}>
              <div
                className="progress-bar"
                style={{ width: `${strengthScore}%`, backgroundColor: strengthColor, transition: "width 0.3s ease" }}
              />
            </div>
          </div>
        )}
      </div>

      <div className="mb-4">
        <label className="form-label fw-medium" style={{ fontSize: 12 }}>Confirmar contraseña</label>
        <div className="input-group">
          <input
            type={showConfirm ? "text" : "password"}
            className={`form-control ${touched && !confirmValid ? "is-invalid" : ""}`}
            placeholder="••••••••"
            value={form.confirmPassword}
            onChange={(e) => setField("confirmPassword", e.target.value)}
            style={{ borderRight: "none" }}
          />
          <button
            type="button"
            className="btn btn-outline-secondary"
            style={{ borderColor: "var(--pt-gray-200)", background: "#fff", color: "var(--pt-gray-600)", borderLeft: "none" }}
            onClick={() => setShowConfirm(!showConfirm)}
            tabIndex={-1}
          >
            {showConfirm ? "Ocultar" : "Mostrar"}
          </button>
        </div>
        {touched && !confirmValid && (
          <div className="text-danger mt-1" style={{ fontSize: "0.875em" }}>Las contraseñas no coinciden.</div>
        )}
      </div>

      <button type="submit" className="pt-btn pt-btn-primary pt-btn-full pt-btn-lg">
        Crear cuenta y continuar
      </button>
    </form>
  );
}
