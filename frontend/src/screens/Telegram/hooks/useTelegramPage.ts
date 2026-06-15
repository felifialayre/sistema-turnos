import { useState } from "react";

import { useAuth } from "@/models/auth/AuthContext";
import { api } from "@/services/apiClient";

export function useTelegramPage() {
  const { user, updateUser } = useAuth();

  const isLinked = Boolean(user?.telegramBotLink);
  const [token, setToken] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);

  const handleLink = async () => {
    if (token.trim().length < 10) return;
    setLoading(true);
    setError(null);
    try {
      await api.post("/user/telegram-token", { token: token.trim() });
      const updated = await api.get<{ telegramBotLink: string }>("/user/me");
      updateUser?.({ telegramBotLink: updated.telegramBotLink });
      setToken("");
    } catch {
      setError("No se pudo vincular el bot. Verificá el token e intentá de nuevo.");
    } finally {
      setLoading(false);
    }
  };

  const handleCopy = () => {
    navigator.clipboard
      .writeText(user?.telegramBotLink ?? "")
      .then(() => {
        setCopied(true);
        setTimeout(() => setCopied(false), 1800);
      })
      .catch(() => {
        setCopied(true);
        setTimeout(() => setCopied(false), 1800);
      });
  };

  return {
    user,
    isLinked,
    token,
    setToken,
    loading,
    error,
    copied,
    handleLink,
    handleCopy,
  };
}

export type UseTelegramPageReturn = ReturnType<typeof useTelegramPage>;
