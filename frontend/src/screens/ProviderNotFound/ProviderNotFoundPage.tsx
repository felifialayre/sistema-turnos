import { Link } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";

export default function ProviderNotFoundPage() {
  return (
    <PublicShell>
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          justifyContent: "center",
          minHeight: "calc(100vh - 60px)",
          textAlign: "center",
          padding: 40,
        }}
      >
        <div style={{ fontSize: 72, marginBottom: 20, opacity: 0.2 }}>🔍</div>
        <div style={{ fontSize: 28, fontWeight: 700, color: "var(--pt-navy)", marginBottom: 8 }}>
          Prestador no encontrado
        </div>
        <div className="pt-text-muted" style={{ maxWidth: 400, marginBottom: 32 }}>
          El link que usaste no corresponde a ningún prestador registrado en TurnosApp. Puede que el link esté incompleto o
          haya expirado.
        </div>
        <Link to="/" className="pt-btn pt-btn-primary pt-btn-lg">Volver al inicio</Link>
      </div>
    </PublicShell>
  );
}
