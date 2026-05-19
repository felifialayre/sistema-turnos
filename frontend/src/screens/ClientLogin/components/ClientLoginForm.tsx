import { type FormEvent, useState } from "react";
import { Link, useNavigate } from "react-router-dom";

import GoogleIcon from "@/components/PublicLayout/GoogleIcon";

export default function ClientLoginForm() {
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");

  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    navigate("/reservar");
  };

  return (
    <form onSubmit={onSubmit} noValidate>
      <div style={{ fontSize: 26, fontWeight: 700, color: "var(--pt-navy)", marginBottom: 6 }}>
        Bienvenido de nuevo
      </div>
      <div className="pt-text-muted" style={{ marginBottom: 32 }}>
        Iniciá sesión para continuar con tu reserva
      </div>
      <div className="pt-form-group">
        <label className="pt-form-label">Email</label>
        <input type="email" className="pt-form-input" placeholder="tu@email.com" value={email} onChange={(e) => setEmail(e.target.value)} />
      </div>
      <div className="pt-form-group" style={{ marginBottom: 8 }}>
        <label className="pt-form-label">Contraseña</label>
        <input type="password" className="pt-form-input" placeholder="••••••••" value={password} onChange={(e) => setPassword(e.target.value)} />
      </div>
      <div style={{ textAlign: "right", marginBottom: 24 }}>
        <a href="#" style={{ fontSize: 13, color: "var(--pt-teal)", textDecoration: "none" }}>
          ¿Olvidaste tu contraseña?
        </a>
      </div>
      <button type="submit" className="pt-btn pt-btn-primary pt-btn-full pt-btn-lg" style={{ marginBottom: 16 }}>
        Iniciar sesión
      </button>
      <div className="pt-divider">o continuá con</div>
      <button type="button" className="pt-social-btn" style={{ marginBottom: 20 }}>
        <GoogleIcon /> Continuar con Google
      </button>
      <div className="pt-text-center">
        <span className="pt-text-muted">¿No tenés cuenta? </span>
        <Link to="/crear-cuenta" style={{ color: "var(--pt-teal)", fontWeight: 600, textDecoration: "none" }}>
          Registrate gratis
        </Link>
      </div>
    </form>
  );
}
