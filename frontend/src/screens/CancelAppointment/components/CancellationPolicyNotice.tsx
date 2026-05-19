export default function CancellationPolicyNotice() {
  return (
    <div
      style={{
        background: "var(--pt-danger-light)",
        borderRadius: "var(--pt-radius)",
        padding: 16,
        textAlign: "left",
        marginBottom: 24,
        borderLeft: "3px solid var(--pt-danger)",
      }}
    >
      <div style={{ fontSize: 13, fontWeight: 600, color: "var(--pt-danger)", marginBottom: 4 }}>
        Política de cancelación
      </div>
      <div style={{ fontSize: 13, color: "var(--pt-gray-600)" }}>
        La seña de <strong>$1.050 no es reembolsable</strong> porque cancelás con menos de 24hs de anticipación.
      </div>
    </div>
  );
}
