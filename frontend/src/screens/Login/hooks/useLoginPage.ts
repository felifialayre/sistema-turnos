import { type FormEvent, useState } from "react";
import { useNavigate } from "react-router-dom";

import { LS_ONBOARDING_DONE } from "@/config";
import { useAuth } from "@/models/auth/AuthContext";
import { ApiError, api } from "@/services/apiClient";

export const MAX_ATTEMPTS = 5;

export function useLoginPage() {
  const { login, logout, loading } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [touched, setTouched] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [attempts, setAttempts] = useState(0);
  const [unconfirmedEmail, setUnconfirmedEmail] = useState<string | null>(null);
  const [resendState, setResendState] = useState<"idle" | "sending" | "sent">("idle");
  const [showPassword, setShowPassword] = useState(false);

  const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
  const passwordValid = password.length >= 8;
  const blocked = attempts >= MAX_ATTEMPTS;

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    setError(null);
    if (!emailValid || !passwordValid || blocked) return;

    try {
      const loggedUser = await login(email.trim(), password);
      if (loggedUser && loggedUser.role === "USER") {
        logout();
        setError("Este email está registrado como cliente. Iniciá sesión en la página de tu prestador.");
        return;
      }
      api.get<{ nombreLocal: string | null }>("/profile")
        .then((p) => {
          navigate(p.nombreLocal || localStorage.getItem(LS_ONBOARDING_DONE) ? "/" : "/onboarding", { replace: true });
        })
        .catch(() => navigate("/", { replace: true }));
    } catch (err) {
      if (err instanceof ApiError) {
        if (err.status === 423) {
          setError("La cuenta se encuentra bloqueada por varios intentos fallidos. Intente más tarde.");
          setAttempts(MAX_ATTEMPTS);
        } else if (err.status === 403) {
          setUnconfirmedEmail(email);
          setError("Tu cuenta aún no fue confirmada. Revisá tu email o reenviá el link de confirmación.");
        } else if (err.status === 401) {
          const match = err.message?.match(/Intento (\d+) de 5/);
          const realAttempts = match ? parseInt(match[1]) : attempts + 1;
          setAttempts(realAttempts);
          if (realAttempts >= MAX_ATTEMPTS) {
            setError("Demasiados intentos fallidos. Esperá unos minutos antes de volver a intentar.");
          } else if (err.message?.includes("al menos 8 caracteres")) {
            setError("La contraseña debe tener al menos 8 caracteres.");
          } else {
            setError("Email o contraseña incorrectos.");
          }
        } else if (err.status === 0) {
          setError("No se pudo conectar con el servidor. Verificá que el backend esté corriendo en localhost:8080.");
        } else {
          setError(err.message ?? "Email o contraseña incorrectos.");
        }
      } else {
        setError("Email o contraseña incorrectos.");
      }
    }
  };

  const handleResend = async () => {
    if (!unconfirmedEmail) return;
    setResendState("sending");
    try {
      await api.post("/users/resend-confirmation", { email: unconfirmedEmail }, { auth: false });
      setResendState("sent");
    } catch {
      setResendState("idle");
      setError("No se pudo reenviar el email. Intentá de nuevo en unos minutos.");
    }
  };

  const handleEmailChange = (value: string) => {
    setEmail(value);
    setAttempts(0);
    setError(null);
  };

  const handlePasswordChange = (value: string) => {
    setPassword(value);
    setAttempts(0);
    setError(null);
  };

  return {
    email,
    password,
    touched,
    error,
    attempts,
    unconfirmedEmail,
    resendState,
    showPassword,
    setShowPassword,
    emailValid,
    passwordValid,
    blocked,
    loading,
    onSubmit,
    handleResend,
    handleEmailChange,
    handlePasswordChange,
  };
}

export type UseLoginPageReturn = ReturnType<typeof useLoginPage>;
