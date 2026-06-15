import { type FormEvent, useState } from "react";
import { useSearchParams } from "react-router-dom";

import { useAuth } from "@/models/auth/AuthContext";

function calculateStrength(pass: string): number {
  let score = 0;
  if (!pass) return 0;
  if (pass.length >= 8) score += 25;
  if (pass.match(/[A-Z]/)) score += 25;
  if (pass.match(/[0-9]/)) score += 25;
  if (pass.match(/[^A-Za-z0-9]/)) score += 25;
  return score;
}

export function useClientSignupForm() {
  const [searchParams] = useSearchParams();
  const { signup, loading } = useAuth();
  const [form, setForm] = useState({ nombre: "", apellido: "", email: "", password: "" });
  const [touched, setTouched] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState(false);

  const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email);
  const passValid = form.password.length >= 8;
  const nombreValid = form.nombre.trim().length > 0;

  const strengthScore = calculateStrength(form.password);
  let strengthColor = "var(--gray-200)";
  let strengthLabel = "";
  if (form.password.length > 0) {
    if (strengthScore <= 25) { strengthColor = "var(--error)"; strengthLabel = "Débil"; }
    else if (strengthScore <= 50) { strengthColor = "#f59e0b"; strengthLabel = "Regular"; }
    else if (strengthScore <= 75) { strengthColor = "var(--teal-400)"; strengthLabel = "Buena"; }
    else { strengthColor = "var(--teal-600)"; strengthLabel = "Fuerte"; }
  }

  const loginQuery = searchParams.toString() ? `?${searchParams.toString()}` : "";
  const setField = (key: keyof typeof form, value: string) => setForm((f) => ({ ...f, [key]: value }));

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    setError("");
    if (!emailValid || !passValid || !nombreValid) return;
    try {
      await signup({
        username: form.email,
        password: form.password,
        nombre: form.nombre,
        apellido: form.apellido,
        rubro: "Cliente",
        role: "USER",
      });
      setSuccess(true);
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo crear la cuenta.");
    }
  };

  return {
    form, touched, showPassword, error, success, loading,
    emailValid, passValid, nombreValid,
    strengthScore, strengthColor, strengthLabel,
    loginQuery, setField, setShowPassword, onSubmit,
  };
}

export type UseClientSignupFormReturn = ReturnType<typeof useClientSignupForm>;
