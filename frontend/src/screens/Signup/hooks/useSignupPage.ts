import { type FormEvent, useState } from "react";

import { useAuth } from "@/models/auth/AuthContext";
import { ApiError } from "@/services/apiClient";

export const RUBROS = ["Peluquería", "Barbería", "Estética", "Médico", "Kinesiología", "Manicura", "Otro"];

function calculateStrength(pass: string): number {
  let score = 0;
  if (!pass) return 0;
  if (pass.length >= 8) score += 25;
  if (pass.match(/[A-Z]/)) score += 25;
  if (pass.match(/[0-9]/)) score += 25;
  if (pass.match(/[^A-Za-z0-9]/)) score += 25;
  return score;
}

export function useSignupPage() {
  const { signup, loading } = useAuth();
  const [form, setForm] = useState({ nombre: "", email: "", rubro: "", password: "" });
  const [touched, setTouched] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);
  const [showPassword, setShowPassword] = useState(false);

  const strengthScore = calculateStrength(form.password);
  let strengthColor = "var(--gray-200)";
  let strengthLabel = "";
  if (form.password.length > 0) {
    if (strengthScore <= 25) { strengthColor = "var(--error)"; strengthLabel = "Débil"; }
    else if (strengthScore <= 50) { strengthColor = "#f59e0b"; strengthLabel = "Regular"; }
    else if (strengthScore <= 75) { strengthColor = "var(--teal-400)"; strengthLabel = "Buena"; }
    else { strengthColor = "var(--teal-600)"; strengthLabel = "Fuerte"; }
  }

  const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email);
  const passValid = form.password.length >= 8;
  const nombreValid = form.nombre.trim().length > 0;
  const rubroValid = !!form.rubro;
  const formValid = emailValid && passValid && nombreValid && rubroValid;

  const setField = (key: keyof typeof form, value: string) =>
    setForm((current) => ({ ...current, [key]: value }));

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    setError(null);
    if (!formValid) return;
    try {
      await signup({
        username: form.email.trim(),
        password: form.password,
        nombre: form.nombre.trim(),
        rubro: form.rubro,
        role: "ADMIN",
      });
      setSuccess(true);
    } catch (err) {
      if (err instanceof ApiError && err.status === 400) setError("Ya existe una cuenta con ese email.");
      else if (err instanceof ApiError && err.status === 0) setError("No se pudo conectar con el servidor.");
      else setError(err instanceof Error ? err.message : "Error al registrarse.");
    }
  };

  return {
    form,
    touched,
    error,
    success,
    showPassword,
    setShowPassword,
    strengthScore,
    strengthColor,
    strengthLabel,
    emailValid,
    passValid,
    nombreValid,
    rubroValid,
    loading,
    setField,
    onSubmit,
  };
}

export type UseSignupPageReturn = ReturnType<typeof useSignupPage>;
