import { useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";

import { useAuth } from "@/models/auth/AuthContext";
import { api } from "@/services/apiClient";

export default function EmailConfirmedPage() {
  const [searchParams] = useSearchParams();
  const { loginWithTokens } = useAuth();
  const navigate = useNavigate();
  const [error, setError] = useState(false);

  useEffect(() => {
    const access = searchParams.get("access");
    const refresh = searchParams.get("refresh");

    if (access && refresh) {
      const user = loginWithTokens(access, refresh);
      if (user.role === "ADMIN") {
        api.get<{ nombreLocal: string | null }>("/profile")
          .then((p) => navigate(p.nombreLocal ? "/?verified=true" : "/onboarding", { replace: true }))
          .catch(() => navigate("/onboarding", { replace: true }));
      } else {
        navigate("/reservar/servicio?verified=true", { replace: true });
      }
    } else {
      setError(true);
    }
  }, [searchParams, loginWithTokens, navigate]);

  if (error) {
    return (
      <div
        style={{
          minHeight: "100vh",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          background: "var(--gray-50)",
        }}
      >
        <div style={{ textAlign: "center" }}>
          <p style={{ color: "var(--gray-400)", fontSize: 14 }}>
            Link inválido o expirado.{" "}
            <a href="/login" style={{ color: "var(--teal-400)" }}>
              Ir al login
            </a>
          </p>
        </div>
      </div>
    );
  }

  return null;
}
