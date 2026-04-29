import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Alert } from "react-bootstrap";
import SplitBranding from "@/components/Branding/SplitBranding";
import { useAuth } from "@/models/auth/AuthContext";
import { ApiError } from "@/services/apiClient";

const RUBROS = ["Peluquería", "Barbería", "Estética", "Médico", "Kinesiología", "Manicura", "Otro"];

export default function SignupPage() {
  const { signup, loading } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ nombre: "", email: "", rubro: "", password: "" });
  const [touched, setTouched] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email);
  const passValid = form.password.length >= 8;
  const nombreValid = form.nombre.trim().length > 0;
  const rubroValid = !!form.rubro;
  const formValid = emailValid && passValid && nombreValid && rubroValid;

  const set = (k: keyof typeof form, v: string) => setForm((f) => ({ ...f, [k]: v }));

  const onSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setTouched(true); setError(null);
    if (!formValid) return;
    try {
      await signup({
        username: form.email.trim(),
        password: form.password,
        nombre: form.nombre.trim(),
        rubro: form.rubro,
        role: "USER",
      });
      navigate("/", { replace: true });
    } catch (err) {
      if (err instanceof ApiError && err.status === 409) setError("Ya existe una cuenta con ese email.");
      else if (err instanceof ApiError && err.status === 0) setError("No se pudo conectar con el servidor.");
      else setError(err instanceof Error ? err.message : "Error al registrarse.");
    }
  };

  return (
    <div className="container-fluid p-0">
      <div className="row g-0">
        <div className="col-lg-6 d-none d-lg-block"><SplitBranding /></div>
        <div className="col-12 col-lg-6">
          <div className="split-right">
            <form className="w-100" style={{ maxWidth: 420 }} onSubmit={onSubmit} noValidate>
              <h2 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">Creá tu cuenta</h2>
              <p style={{ fontSize: 14, color: "var(--gray-400)" }} className="mb-4">
                ¿Ya tenés una?{" "}
                <Link to="/login" style={{ color: "var(--teal-400)", textDecoration: "none", fontWeight: 500 }}>Iniciá sesión</Link>
              </p>

              {error && <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>{error}</Alert>}

              <div className="mb-3">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Nombre</label>
                <input className={`form-control ${touched && !nombreValid ? "is-invalid" : ""}`}
                       value={form.nombre} onChange={(e) => set("nombre", e.target.value)}
                       placeholder="Juan Pérez" />
                {touched && !nombreValid && <div className="invalid-feedback d-block">Ingresá tu nombre.</div>}
              </div>

              <div className="mb-3">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Rubro</label>
                <select className={`form-select ${touched && !rubroValid ? "is-invalid" : ""}`}
                        value={form.rubro} onChange={(e) => set("rubro", e.target.value)}>
                  <option value="">Seleccioná un rubro…</option>
                  {RUBROS.map((r) => <option key={r} value={r}>{r}</option>)}
                </select>
                {touched && !rubroValid && <div className="invalid-feedback d-block">Elegí un rubro.</div>}
              </div>

              <div className="mb-3">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Correo electrónico</label>
                <input type="email" className={`form-control ${touched && !emailValid ? "is-invalid" : ""}`}
                       value={form.email} onChange={(e) => set("email", e.target.value)}
                       placeholder="usuario@mail.com" />
                {touched && !emailValid && <div className="invalid-feedback d-block">Ingresá un email válido.</div>}
              </div>

              <div className="mb-4">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Contraseña</label>
                <input type="password" className={`form-control ${touched && !passValid ? "is-invalid" : ""}`}
                       value={form.password} onChange={(e) => set("password", e.target.value)}
                       placeholder="Mínimo 8 caracteres" />
                {touched && !passValid && <div className="invalid-feedback d-block">La contraseña debe tener al menos 8 caracteres.</div>}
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