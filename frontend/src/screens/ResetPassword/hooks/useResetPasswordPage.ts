import { useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";

import { api } from "@/services/apiClient";

export function useResetPasswordPage(loginRoute: string, forgotRoute: string) {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const token = searchParams.get("token") ?? "";

  const [newPassword, setNewPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [done, setDone] = useState(false);

  const handleSubmit = async () => {
    setError("");
    if (!token) { setError("El enlace no es válido."); return; }
    if (newPassword.length < 8) { setError("La contraseña debe tener al menos 8 caracteres."); return; }
    if (newPassword !== confirm) { setError("Las contraseñas no coinciden."); return; }
    setLoading(true);
    try {
      await api.post("/auth/reset-password", { token, newPassword }, { auth: false });
      setDone(true);
      setTimeout(() => navigate(loginRoute), 3000);
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : "";
      setError(msg || "El enlace es inválido o ya expiró. Solicitá uno nuevo.");
    } finally {
      setLoading(false);
    }
  };

  return { token, newPassword, confirm, loading, error, done, loginRoute, forgotRoute, setNewPassword, setConfirm, handleSubmit };
}

export type UseResetPasswordPageReturn = ReturnType<typeof useResetPasswordPage>;
