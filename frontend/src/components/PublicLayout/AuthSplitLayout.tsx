import { type ReactNode } from "react";

interface AuthSplitLayoutProps {
  side: ReactNode;
  children: ReactNode;
}

export default function AuthSplitLayout({ side, children }: AuthSplitLayoutProps) {
  return (
    <div className="pt-auth-split-grid" style={{ minHeight: "100vh" }}>

      <div
        className="d-none d-lg-flex pt-auth-split-left"
        style={{
          background: "#1a1a2e",
          minHeight: "100vh",
          padding: 48,
          position: "relative",
          overflow: "hidden",
          flexDirection: "column",
          justifyContent: "space-between",
          color: "#fff",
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

        <div style={{ display: "flex", alignItems: "center", gap: 10, position: "relative", zIndex: 1 }}>
          <div style={{
            width: 38, height: 38, background: "#1da896", borderRadius: 10,
            display: "flex", alignItems: "center", justifyContent: "center", fontSize: 18,
          }}>📅</div>
          <div>
            <div style={{ fontSize: 20, fontWeight: 600, color: "#fff" }}>TurnosApp</div>
            <div style={{ fontSize: 10, color: "#6b8bbf", letterSpacing: "0.1em", textTransform: "uppercase", fontFamily: "monospace" }}>
              Gestión de turnos
            </div>
          </div>
        </div>

        <div style={{ position: "relative", zIndex: 1 }}>{side}</div>

        <div style={{ color: "#6b8bbf", fontFamily: "monospace", fontSize: 12, position: "relative", zIndex: 1 }}>
          © 2026 TurnosApp · v1.0.0
        </div>
      </div>

      <div style={{
        background: "#fff",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        padding: "48px 40px",
        minHeight: "100vh",
      }}>
        <div style={{ maxWidth: 420, width: "100%" }}>
          {children}
        </div>
      </div>

    </div>
  );
}