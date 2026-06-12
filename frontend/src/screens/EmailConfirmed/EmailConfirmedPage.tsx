import { useEffect, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";

import { useAuth } from "@/models/auth/AuthContext";
import { UserRole } from "@/models/enums";
import { api } from "@/services/apiClient";
import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

type PageState = "loading" | "already_confirmed" | "invalid_token" | "error";

export default function EmailConfirmedPage() {
  const [searchParams] = useSearchParams();
  const { loginWithTokens, user } = useAuth();
  const navigate = useNavigate();
  const [state, setState] = useState<PageState>("loading");

  useEffect(() => {
    const error  = searchParams.get("error");
    const access  = searchParams.get("access");
    const refresh = searchParams.get("refresh");

    if (error === "already_confirmed") { setState("already_confirmed"); return; }
    if (error === "invalid_token")     { setState("invalid_token");     return; }

    if (access && refresh) {
      const user = loginWithTokens(access, refresh);
      if (user.role === UserRole.ADMIN) {
        api.get<{ nombreLocal: string | null }>("/profile")
          .then((p) => navigate(p.nombreLocal ? "/?verified=true" : "/onboarding", { replace: true }))
          .catch(() => navigate("/onboarding", { replace: true }));
      } else {
        const provider = readPublicBookingProvider();
        const destination = provider?.slug
          ? `/p/${provider.slug}?verified=true`
          : "/";
        navigate(destination, { replace: true });
      }
    } else {
      setState("error");
    }
  }, [searchParams, loginWithTokens, navigate]);

  if (state === "loading") return null;

  const Shell = ({ children }: { children: React.ReactNode }) => (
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
      {/* Logo */}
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

  // invalid_token or generic error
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