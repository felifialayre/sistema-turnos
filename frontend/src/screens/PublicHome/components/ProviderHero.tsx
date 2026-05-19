export default function ProviderHero() {
  return (
    <div
      style={{
        background: "linear-gradient(135deg, var(--pt-navy) 0%, var(--pt-navy-mid) 100%)",
        color: "white",
        padding: "56px 40px",
      }}
    >
      <div
        style={{
          maxWidth: 1100,
          margin: "0 auto",
          display: "grid",
          gridTemplateColumns: "1fr 1fr",
          gap: 48,
          alignItems: "center",
        }}
      >
        <div>
          <div
            style={{
              width: 80,
              height: 80,
              borderRadius: "50%",
              background: "var(--pt-teal)",
              color: "white",
              fontSize: 32,
              fontWeight: 600,
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              marginBottom: 16,
              border: "3px solid rgba(255,255,255,0.2)",
            }}
          >
            IR
          </div>
          <div style={{ fontSize: 32, fontWeight: 700, marginBottom: 6 }}>Iramos Estética</div>
          <div style={{ fontSize: 15, color: "rgba(255,255,255,0.65)", marginBottom: 20 }}>
            Peluquería y estética · Buenos Aires
          </div>
          <div style={{ display: "flex", gap: 28 }}>
            <div>
              <div style={{ fontSize: 20, fontWeight: 700 }}>4.9 ★</div>
              <div style={{ fontSize: 12, color: "rgba(255,255,255,0.55)" }}>valoración</div>
            </div>
            <div>
              <div style={{ fontSize: 20, fontWeight: 700 }}>6</div>
              <div style={{ fontSize: 12, color: "rgba(255,255,255,0.55)" }}>servicios</div>
            </div>
            <div>
              <div style={{ fontSize: 20, fontWeight: 700 }}>+200</div>
              <div style={{ fontSize: 12, color: "rgba(255,255,255,0.55)" }}>turnos realizados</div>
            </div>
          </div>
        </div>
        <div style={{ background: "rgba(255,255,255,0.07)", borderRadius: 16, padding: 24 }}>
          <div style={{ fontSize: 14, color: "rgba(255,255,255,0.7)", marginBottom: 6 }}>Horarios de atención</div>
          <div style={{ display: "grid", gap: 8 }}>
            {[
              ["Lunes a Viernes", "09:00 – 18:00"],
              ["Sábados", "09:00 – 14:00"],
            ].map(([k, v]) => (
              <div key={k} style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
                <span style={{ color: "rgba(255,255,255,0.65)" }}>{k}</span>
                <strong>{v}</strong>
              </div>
            ))}
            <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
              <span style={{ color: "rgba(255,255,255,0.65)" }}>Domingos</span>
              <strong style={{ color: "rgba(255,255,255,0.4)" }}>Cerrado</strong>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
