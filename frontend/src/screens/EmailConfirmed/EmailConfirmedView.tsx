import { type ReactNode } from "react";
import { Link } from "react-router-dom";

import type { UseEmailConfirmedPageReturn } from "./hooks/useEmailConfirmedPage";

function Shell({ children }: { children: ReactNode }) {
  return (
    <div style={{
      minHeight: "100vh",
      display: "flex",
      flexDirection: "column",
      alignItems: "center",
      justifyContent: "center",
      background: "var(--gray-50)",
      padding: "24px 16px",
      fontFamily: "'DM Sans', sans-serif",
    }}>
      <div style={{ display: "flex", alignItems: "center", gap: 10, marginBottom: 36 }}>
        <div style={{
          width: 36, height: 36, background: "#2a9d8f", borderRadius: 8,
          display: "flex", alignItems: "center", justifyContent: "center", fontSize: 18,
        }}>📅</div>
        <span style={{ fontSize: 18, fontWeight: 700, color: "#1a3a4a" }}>TurnosApp</span>
      </div>
      <div style={{
        background: "white", borderRadius: 16,
        boxShadow: "0 4px 24px rgba(0,0,0,.08)",
        padding: "40px 36px",
        maxWidth: 440, width: "100%",
        textAlign: "center",
      }}>
        {children}
      </div>
    </div>
  );
}

export default function EmailConfirmedView({ state, user }: UseEmailConfirmedPageReturn) {
  if (state === "loading") return null;

  if (state === "already_confirmed") {
    return (
      <Shell>
        <div style={{
          width: 64, height: 64, background: "#e1f5ee", borderRadius: "50%",
          display: "flex", alignItems: "center", justifyContent: "center",
          margin: "0 auto 20px",
        }}>
          <svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="#2a9d8f" strokeWidth="2.5">
            <polyline points="20 6 9 17 4 12" />
          </svg>
        </div>
        <h2 style={{ fontSize: 22, fontWeight: 700, color: "#1a3a4a", marginBottom: 10 }}>
          Tu cuenta ya está verificada
        </h2>
        <p style={{ fontSize: 14, color: "#6c757d", lineHeight: 1.7, marginBottom: 28 }}>
          Este link de confirmación ya fue usado anteriormente. Tu cuenta está activa y podés iniciar sesión normalmente.
        </p>
        <Link
          to={user ? "/" : "/login"}
          className="btn-teal"
          style={{
            display: "inline-block", width: "100%",
            padding: "12px", fontWeight: 600, fontSize: 15,
            borderRadius: 8, textDecoration: "none", textAlign: "center",
          }}
        >
          {user ? "Ir al dashboard" : "Ir al inicio de sesión"}
        </Link>
      </Shell>
    );
  }

  return (
    <Shell>
      <div style={{
        width: 64, height: 64, background: "#fde8e8", borderRadius: "50%",
        display: "flex", alignItems: "center", justifyContent: "center",
        margin: "0 auto 20px", fontSize: 28,
      }}>⚠️</div>
      <h2 style={{ fontSize: 22, fontWeight: 700, color: "#1a3a4a", marginBottom: 10 }}>
        Link inválido o expirado
      </h2>
      <p style={{ fontSize: 14, color: "#6c757d", lineHeight: 1.7, marginBottom: 28 }}>
        El enlace de confirmación no es válido o ya expiró. Si acabás de registrarte, revisá tu casilla de email y buscá el mensaje más reciente.
      </p>
      <Link
        to={user ? "/" : "/login"}
        className="btn-teal"
        style={{
          display: "inline-block", width: "100%",
          padding: "12px", fontWeight: 600, fontSize: 15,
          borderRadius: 8, textDecoration: "none", textAlign: "center",
        }}
      >
        {user ? "Ir al dashboard" : "Ir al inicio de sesión"}
      </Link>
    </Shell>
  );
}
