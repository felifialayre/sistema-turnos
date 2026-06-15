import { useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";

import { useAuth } from "@/models/auth/AuthContext";
import { UserRole } from "@/models/enums";
import { api } from "@/services/apiClient";
import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

type PageState = "loading" | "already_confirmed" | "invalid_token" | "error";

export function useEmailConfirmedPage() {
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
      const loggedUser = loginWithTokens(access, refresh);
      if (loggedUser.role === UserRole.ADMIN) {
        api.get<{ nombreLocal: string | null }>("/profile")
          .then((p) => navigate(p.nombreLocal ? "/?verified=true" : "/onboarding", { replace: true }))
          .catch(() => navigate("/onboarding", { replace: true }));
      } else {
        const provider = readPublicBookingProvider();
        const destination = provider?.slug ? `/p/${provider.slug}?verified=true` : "/";
        navigate(destination, { replace: true });
      }
    } else {
      setState("error");
    }
  }, [searchParams, loginWithTokens, navigate]);

  return { state, user };
}

export type UseEmailConfirmedPageReturn = ReturnType<typeof useEmailConfirmedPage>;
