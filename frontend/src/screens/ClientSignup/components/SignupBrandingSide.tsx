const benefits = [
  { title: "Historial de turnos", desc: "Todos tus turnos en un solo lugar" },
  { title: "Cancelación fácil", desc: "Sin llamar, desde el link en tu email" },
  { title: "Recordatorios automáticos", desc: "Por Telegram o email" },
];

export default function SignupBrandingSide() {
  return (
    <>
      <div style={{ fontSize: 13, color: "rgba(255,255,255,0.5)", textTransform: "uppercase", letterSpacing: 1, marginBottom: 12 }}>
        Creá tu cuenta en
      </div>
      <div style={{ fontSize: 28, fontWeight: 700, marginBottom: 8 }}>TurnosApp</div>
      <div style={{ fontSize: 15, color: "rgba(255,255,255,0.65)", marginBottom: 40 }}>
        Gratis · Sin tarjeta de crédito
      </div>
      <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
        {benefits.map((b) => (
          <div key={b.title} style={{ display: "flex", alignItems: "flex-start", gap: 14 }}>
            <div
              style={{
                width: 40,
                height: 40,
                background: "var(--pt-teal)",
                borderRadius: 10,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                fontSize: 18,
                flexShrink: 0,
              }}
            >
              ✓
            </div>
            <div>
              <div style={{ fontWeight: 600, marginBottom: 3 }}>{b.title}</div>
              <div style={{ fontSize: 13, color: "rgba(255,255,255,0.65)" }}>{b.desc}</div>
            </div>
          </div>
        ))}
      </div>
    </>
  );
}
