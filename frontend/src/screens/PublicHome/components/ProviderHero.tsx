const DIA_LABELS: Record<number, string> = {
  1: "Lunes", 2: "Martes", 3: "Miércoles", 4: "Jueves",
  5: "Viernes", 6: "Sábado", 7: "Domingo",
};

function rangeLabel(start: number, end: number): string {
  if (start === end) return DIA_LABELS[start];
  if (end - start === 1) return `${DIA_LABELS[start]} y ${DIA_LABELS[end]}`;
  return `${DIA_LABELS[start]} a ${DIA_LABELS[end]}`;
}

function diasGroups(dias: number[]): string[] {
  const sorted = [...dias].sort((a, b) => a - b);
  const groups: string[] = [];
  let start = sorted[0], end = sorted[0];
  for (let i = 1; i < sorted.length; i++) {
    if (sorted[i] === end + 1) { end = sorted[i]; }
    else { groups.push(rangeLabel(start, end)); start = sorted[i]; end = sorted[i]; }
  }
  groups.push(rangeLabel(start, end));
  return groups;
}

type ProviderHeroProps = {
  name: string;
  rubro: string;
  servicesCount: number;
  horarioApertura?: string | null;
  horarioCierre?: string | null;
  diasAtencion?: number[] | null;
};

export default function ProviderHero({ name, rubro, servicesCount, horarioApertura, horarioCierre, diasAtencion }: ProviderHeroProps) {
  const initials = name
    .split(" ")
    .filter(Boolean)
    .map((part) => part[0])
    .slice(0, 2)
    .join("")
    .toUpperCase();

  return (
    <div
      style={{
        background: "#1a1a2e",
        color: "white",
        padding: "clamp(32px, 6vw, 56px) clamp(16px, 4vw, 40px)",
        position: "relative",
        overflow: "hidden",
      }}
    >
      <div style={{
        position: "absolute", top: -80, right: -80, width: 320, height: 320,
        borderRadius: "50%", background: "radial-gradient(circle, rgba(29,168,150,0.18) 0%, transparent 70%)",
        pointerEvents: "none",
      }} />
      <div style={{
        position: "absolute", bottom: -60, left: -60, width: 240, height: 240,
        borderRadius: "50%", background: "radial-gradient(circle, rgba(61,90,138,0.25) 0%, transparent 70%)",
        pointerEvents: "none",
      }} />

      <div className="pt-grid-2" style={{ maxWidth: 1100, margin: "0 auto", gap: 32, alignItems: "center", position: "relative", zIndex: 1 }}>
        <div>
          <div
            style={{
              width: 80, height: 80, borderRadius: "50%",
              background: "var(--pt-teal)", color: "white",
              fontSize: 28, fontWeight: 600,
              display: "flex", alignItems: "center", justifyContent: "center",
              marginBottom: 16, border: "3px solid rgba(255,255,255,0.2)",
            }}
          >
            {initials || "PT"}
          </div>
          <div style={{ fontSize: "clamp(24px, 4vw, 32px)", fontWeight: 700, marginBottom: 6 }}>{name}</div>
          <div style={{ fontSize: 15, color: "rgba(255,255,255,0.65)", marginBottom: 20 }}>
            {rubro} · Buenos Aires
          </div>
          <div style={{ display: "flex", gap: 28, flexWrap: "wrap" }}>
            <div>
              <div style={{ fontSize: 20, fontWeight: 700 }}>4.9 ★</div>
              <div style={{ fontSize: 12, color: "rgba(255,255,255,0.55)" }}>valoración</div>
            </div>
            <div>
              <div style={{ fontSize: 20, fontWeight: 700 }}>{servicesCount}</div>
              <div style={{ fontSize: 12, color: "rgba(255,255,255,0.55)" }}>servicios</div>
            </div>
            <div>
              <div style={{ fontSize: 20, fontWeight: 700 }}>+200</div>
              <div style={{ fontSize: 12, color: "rgba(255,255,255,0.55)" }}>turnos realizados</div>
            </div>
          </div>
        </div>
        {(horarioApertura || diasAtencion) && (
          <div style={{ background: "rgba(255,255,255,0.07)", borderRadius: 16, padding: 24 }}>
            <div style={{ fontSize: 14, color: "rgba(255,255,255,0.7)", marginBottom: 10 }}>Horarios de atención</div>
            <div style={{ display: "grid", gap: 8 }}>
              {diasAtencion && diasAtencion.length > 0 ? (
                <>
                  {diasGroups(diasAtencion).map((label) => (
                    <div key={label} style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
                      <span style={{ color: "rgba(255,255,255,0.65)" }}>{label}</span>
                      <strong>{horarioApertura && horarioCierre ? `${horarioApertura} – ${horarioCierre}` : "—"}</strong>
                    </div>
                  ))}
                  {[1,2,3,4,5,6,7].filter(d => !diasAtencion.includes(d)).map(d => (
                    <div key={d} style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
                      <span style={{ color: "rgba(255,255,255,0.65)" }}>{DIA_LABELS[d]}</span>
                      <strong style={{ color: "rgba(255,255,255,0.4)" }}>Cerrado</strong>
                    </div>
                  ))}
                </>
              ) : (
                <div style={{ display: "flex", justifyContent: "space-between", fontSize: 14 }}>
                  <span style={{ color: "rgba(255,255,255,0.65)" }}>Horario</span>
                  <strong>{horarioApertura} – {horarioCierre}</strong>
                </div>
              )}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
