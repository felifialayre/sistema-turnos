import { type FormEvent, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";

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
    return (
      <div className="w-100 text-center" style={{ maxWidth: 420 }}>
        <div style={{ fontSize: 56, marginBottom: 16 }}>📬</div>
        <h2 style={{ fontSize: 24, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-2">
          Revisá tu email
        </h2>
        <p style={{ fontSize: 14, color: "var(--pt-gray-500)", lineHeight: 1.6 }} className="mb-4">
          Te enviamos un mail a <strong>{form.email}</strong> con un link para confirmar tu cuenta. Hacé clic en
          el botón del mail para activarla.
        </p>
        <p style={{ fontSize: 13, color: "var(--pt-gray-500)" }}>
          ¿Ya confirmaste?{" "}
          <Link
            to={`/cliente/login${loginQuery}`}
            style={{ color: "var(--pt-teal)", textDecoration: "none", fontWeight: 500 }}
          >
            Iniciá sesión
          </Link>
        </p>
      </div>
    );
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
