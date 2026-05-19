import { type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";

import GoogleIcon from "@/components/PublicLayout/GoogleIcon";

export default function ClientSignupForm() {
  const navigate = useNavigate();

  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    navigate("/reservar");
  };

  return (
    <form onSubmit={onSubmit} noValidate>
      <div style={{ fontSize: 26, fontWeight: 700, color: "var(--pt-navy)", marginBottom: 6 }}>Crear cuenta</div>
      <div className="pt-text-muted" style={{ marginBottom: 28 }}>
        Reservá en <strong>Iramos Estética</strong> y gestioná tus turnos
      </div>
      <div className="pt-form-row">
        <div className="pt-form-group">
          <label className="pt-form-label">Nombre</label>
          <input type="text" className="pt-form-input" placeholder="Ana" />
        </div>
        <div className="pt-form-group">
          <label className="pt-form-label">Apellido</label>
          <input type="text" className="pt-form-input" placeholder="García" />
        </div>
      </div>
      <div className="pt-form-group">
        <label className="pt-form-label">Email</label>
        <input type="email" className="pt-form-input" placeholder="tu@email.com" />
      </div>
      <div className="pt-form-group">
        <label className="pt-form-label">
          Teléfono{" "}
          <span style={{ color: "var(--pt-gray-400)", fontWeight: 400, textTransform: "none" }}>(opcional)</span>
        </label>
        <input type="tel" className="pt-form-input" placeholder="+54 11 xxxx xxxx" />
      </div>
      <div className="pt-form-row">
        <div className="pt-form-group">
          <label className="pt-form-label">Contraseña</label>
          <input type="password" className="pt-form-input" placeholder="Mín. 8 caracteres" />
        </div>
        <div className="pt-form-group">
          <label className="pt-form-label">Confirmar</label>
          <input type="password" className="pt-form-input" placeholder="••••••••" />
        </div>
      </div>
      <button type="submit" className="pt-btn pt-btn-primary pt-btn-full pt-btn-lg" style={{ marginBottom: 16 }}>
        Crear cuenta y continuar
      </button>
      <div className="pt-divider">o registrate con</div>
      <button type="button" className="pt-social-btn" style={{ marginBottom: 20 }}>
        <GoogleIcon /> Continuar con Google
      </button>
      <div className="pt-text-center">
        <span className="pt-text-muted">¿Ya tenés cuenta? </span>
        <Link to="/ingresar" style={{ color: "var(--pt-teal)", fontWeight: 600, textDecoration: "none" }}>
          Iniciá sesión
        </Link>
      </div>
    </form>
  );
}
