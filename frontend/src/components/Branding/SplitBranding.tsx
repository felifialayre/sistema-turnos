/** Panel izquierdo navy/teal compartido por Login y Signup. */
export default function SplitBranding() {
  const features = [
    "Reservas online 24/7 vía Telegram",
    "Recordatorios automáticos para clientes",
    "Panel de múltiples profesionales",
    "Reportes y estadísticas en tiempo real",
  ];
  return (
    <div className="split-left h-100">
      <div className="d-flex align-items-center gap-2 position-relative" style={{ zIndex: 1 }}>
        <div className="brand-logo">📅</div>
        <div>
          <div className="brand-title">TurnosApp</div>
          <div className="brand-sub">Gestión de turnos</div>
        </div>
      </div>
      <div className="position-relative" style={{ zIndex: 1 }}>
        <h1 className="headline-xl mb-3">
          Gestioná tus
          <br />
          turnos <span>sin fricción</span>
        </h1>
        <p style={{ color: "var(--navy-300)", maxWidth: 320, lineHeight: 1.7 }}>
          Una plataforma completa para coordinar agenda, clientes y profesionales en un solo lugar.
        </p>
        <ul className="list-unstyled d-flex flex-column gap-3 mt-4">
          {features.map((f) => (
            <li key={f} className="d-flex align-items-center gap-3">
              <span style={{ width: 8, height: 8, borderRadius: "50%", background: "var(--teal-400)" }} />
              <span style={{ color: "rgba(255,255,255,.65)", fontSize: 14 }}>{f}</span>
            </li>
          ))}
        </ul>
      </div>
      <div
        style={{ color: "var(--navy-300)", fontFamily: "var(--mono)", fontSize: 12, position: "relative", zIndex: 1 }}
      >
        © 2026 TurnosApp · v1.0.0
      </div>
    </div>
  );
}
