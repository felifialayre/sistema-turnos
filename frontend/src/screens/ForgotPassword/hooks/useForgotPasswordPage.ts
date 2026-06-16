import { useState } from "react";

import { api } from "@/services/apiClient";

export function useForgotPasswordPage(loginRoute: string) {
  const [email, setEmail] = useState("");
  const [sent, setSent] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const handleSubmit = async () => {
    setError("");
    if (!email.trim()) { setError("Ingresá tu email."); return; }
    setLoading(true);
    try {
      await api.post("/auth/forgot-password", { email }, { auth: false });
    } catch {
      // always show success to avoid revealing whether the email exists
    } finally {
      setSent(true);
      setLoading(false);
    }
  };

  return { email, sent, loading, error, loginRoute, setEmail, handleSubmit };
}

export type UseForgotPasswordPageReturn = ReturnType<typeof useForgotPasswordPage>;
