import { Link } from "react-router-dom";

export default function BookingPromptCard() {
  return (
    <div className="pt-sidebar">
      <div style={{ fontSize: 16, fontWeight: 600, marginBottom: 16 }}>Reservar turno</div>
      <div style={{ fontSize: 14, color: "var(--pt-gray-500)", marginBottom: 20 }}>
        Elegí un servicio y encontrá el horario que más te convenga.
      </div>
      <Link to="/reservar/servicio" className="pt-btn pt-btn-primary pt-btn-full pt-btn-lg" style={{ marginBottom: 12 }}>
        Reservar ahora
      </Link>
      <Link to="/cliente/login" className="pt-btn pt-btn-outline pt-btn-full">Ya tengo cuenta</Link>
      <div style={{ marginTop: 20, paddingTop: 16, borderTop: "1px solid var(--pt-gray-200)" }}>
        <div style={{ fontSize: 12, color: "var(--pt-gray-400)", textAlign: "center" }}>
          Al reservar aceptás los términos de uso de TurnosApp
        </div>
      </div>
    </div>
  );
}
