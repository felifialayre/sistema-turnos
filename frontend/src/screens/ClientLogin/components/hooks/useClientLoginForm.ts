import { type FormEvent, useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";

import { useAuth } from "@/models/auth/AuthContext";
import { ApiError } from "@/services/apiClient";
import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

export const MAX_ATTEMPTS = 5;

export function useClientLoginForm() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { user, login, logout, loading } = useAuth();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [touched, setTouched] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [attempts, setAttempts] = useState(0);

  useEffect(() => {
    if (!user || user.role !== "USER") return;
    const next = searchParams.get("next");
    if (next) navigate(next, { replace: true });
    else {
      const provider = readPublicBookingProvider();
      navigate(provider?.slug ? `/p/${provider.slug}` : "/mis-turnos", { replace: true });
    }
  }, [navigate, user, searchParams]);

  const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
  const passwordValid = password.length >= 8;
  const blocked = attempts >= MAX_ATTEMPTS;
  const loginQuery = searchParams.toString() ? `?${searchParams.toString()}` : "";

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    setError("");
    if (!emailValid || !passwordValid || blocked) return;
    try {
      const loggedUser = await login(email, password);
      if (loggedUser && loggedUser.role === "ADMIN") {
        logout();
        setError("Este email está registrado como prestador. Iniciá sesión en el panel del prestador.");
        return;
      }
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.status === 423) {
          setError("La cuenta se encuentra bloqueada por varios intentos fallidos. Intentá más tarde.");
          setAttempts(MAX_ATTEMPTS);
        } else if (err.status === 401) {
          const match = err.message?.match(/Intento (\d+) de 5/);
          const realAttempts = match ? parseInt(match[1]) : attempts + 1;
          setAttempts(realAttempts);
          setError(realAttempts >= MAX_ATTEMPTS
            ? "Demasiados intentos fallidos. Esperá unos minutos antes de volver a intentar."
            : "Email o contraseña incorrectos.");
        } else {
          setError(err.message ?? "Email o contraseña incorrectos.");
        }
      } else {
        setError("Email o contraseña incorrectos.");
      }
    }
  };

  return {
    email, password, touched, showPassword, error, attempts,
    emailValid, passwordValid, blocked, loading, loginQuery,
    setEmail, setPassword, setShowPassword, setAttempts, setError,
    onSubmit,
  };
}

export type UseClientLoginFormReturn = ReturnType<typeof useClientLoginForm>;
