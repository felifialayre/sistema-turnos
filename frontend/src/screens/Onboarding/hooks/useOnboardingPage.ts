import { useState } from "react";
import { useNavigate } from "react-router-dom";

import { LS_ONBOARDING_DONE } from "@/config";
import { api } from "@/services/apiClient";

export interface DaySchedule {
  apertura: string;
  cierre: string;
}

export const DIAS = [
  { num: 1, label: "Lunes" },
  { num: 2, label: "Martes" },
  { num: 3, label: "Miércoles" },
  { num: 4, label: "Jueves" },
  { num: 5, label: "Viernes" },
  { num: 6, label: "Sábado" },
  { num: 7, label: "Domingo" },
];

export const DEFAULT_APERTURA = "09:00";
export const DEFAULT_CIERRE = "18:00";
export const ALIAS_MAX = 20;

const ALIAS_REGEX = /^[a-zA-Z0-9.-]+$/;

function buildDefaultSchedule(dias: number[]): Record<number, DaySchedule> {
  return Object.fromEntries(dias.map((d) => [d, { apertura: DEFAULT_APERTURA, cierre: DEFAULT_CIERRE }]));
}

export function useOnboardingPage() {
  const navigate = useNavigate();
  const [step, setStep] = useState(1);
  const [saving, setSaving] = useState(false);

  const [nombreLocal, setNombreLocal] = useState("");
  const [nombreError, setNombreError] = useState<string | null>(null);

  const [transferAlias, setTransferAlias] = useState("");
  const [aliasError, setAliasError] = useState<string | null>(null);

  const [diasAtencion, setDiasAtencion] = useState([1, 2, 3, 4, 5]);
  const [horariosPorDia, setHorariosPorDia] = useState<Record<number, DaySchedule>>(
    buildDefaultSchedule([1, 2, 3, 4, 5]),
  );
  const [horarioError, setHorarioError] = useState<string | null>(null);

  const handleContinueStep1 = async () => {
    const nombre = nombreLocal.trim();
    if (!nombre) return;
    setNombreError(null);
    setSaving(true);
    try {
      await api.put("/profile", { nombreLocal: nombre });
      setStep(2);
    } catch {
      setNombreError("No se pudo guardar el nombre. Intentá de nuevo.");
    } finally {
      setSaving(false);
    }
  };

  const handleAliasChange = (value: string) => {
    const limpio = value.replace(/[^a-zA-Z0-9.-]/g, "").slice(0, ALIAS_MAX);
    setTransferAlias(limpio);
    if (aliasError) setAliasError(null);
  };

  const handleContinueStep2 = async () => {
    const alias = transferAlias.trim();
    if (!alias) { setAliasError("El alias es obligatorio."); return; }
    if (alias.length > ALIAS_MAX) { setAliasError(`El alias no puede tener más de ${ALIAS_MAX} caracteres.`); return; }
    if (!ALIAS_REGEX.test(alias)) { setAliasError("Sólo se permiten letras, números, punto y guion."); return; }
    setAliasError(null);
    setSaving(true);
    try {
      await api.put("/profile", { transferAlias: alias });
      setStep(3);
    } catch {
      setAliasError("No se pudo guardar el alias. Intentá de nuevo.");
    } finally {
      setSaving(false);
    }
  };

  const toggleDia = (num: number) => {
    setDiasAtencion((prev) => {
      const activo = prev.includes(num);
      const nuevos = activo ? prev.filter((d) => d !== num) : [...prev, num].sort((a, b) => a - b);
      if (!activo) {
        setHorariosPorDia((h) => ({ ...h, [num]: h[num] ?? { apertura: DEFAULT_APERTURA, cierre: DEFAULT_CIERRE } }));
      }
      return nuevos;
    });
  };

  const setDaySchedule = (dia: number, field: keyof DaySchedule, value: string) => {
    setHorariosPorDia((prev) => ({ ...prev, [dia]: { ...prev[dia], [field]: value } }));
  };

  const handleSave = async () => {
    setHorarioError(null);
    for (const d of diasAtencion) {
      const h = horariosPorDia[d];
      if (h && h.cierre <= h.apertura) {
        const nombre = DIAS.find((x) => x.num === d)?.label ?? d;
        setHorarioError(`El horario de cierre del ${String(nombre)} debe ser posterior al de apertura.`);
        return;
      }
    }
    setSaving(true);
    try {
      const horariosFiltrados = Object.fromEntries(
        diasAtencion.filter((d) => horariosPorDia[d]).map((d) => [d, horariosPorDia[d]]),
      );
      await api.put("/profile", { nombreLocal, transferAlias, diasAtencion, horariosPorDia: horariosFiltrados });
      localStorage.setItem(LS_ONBOARDING_DONE, "1");
      setStep(4);
    } catch {
      setHorarioError("No se pudo guardar. Intentá de nuevo.");
    } finally {
      setSaving(false);
    }
  };

  const handleSkip = () => {
    localStorage.setItem(LS_ONBOARDING_DONE, "1");
    navigate("/?setup=skip", { replace: true });
  };

  const handleFinish = () => {
    navigate("/?setup=done", { replace: true });
  };

  return {
    step,
    setStep,
    saving,
    nombreLocal,
    setNombreLocal,
    nombreError,
    transferAlias,
    aliasError,
    diasAtencion,
    horariosPorDia,
    horarioError,
    handleContinueStep1,
    handleAliasChange,
    handleContinueStep2,
    toggleDia,
    setDaySchedule,
    handleSave,
    handleSkip,
    handleFinish,
  };
}

export type UseOnboardingPageReturn = ReturnType<typeof useOnboardingPage>;
