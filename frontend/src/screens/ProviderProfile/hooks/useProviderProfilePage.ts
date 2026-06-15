import { useEffect, useState } from "react";

import { useAuth } from "@/models/auth/AuthContext";
import { api } from "@/services/apiClient";

export interface DaySchedule { apertura: string; cierre: string; }

export interface ProviderProfile {
  nombre: string;
  username: string;
  rubro: string;
  nombreLocal: string | null;
  horarioApertura: string | null;
  horarioCierre: string | null;
  diasAtencion: number[] | null;
  horariosPorDia: Record<number, DaySchedule> | null;
  transferAlias: string | null;
}

export const DIAS = [
  { num: 1, label: "Lunes",     short: "Lu" },
  { num: 2, label: "Martes",    short: "Ma" },
  { num: 3, label: "Miércoles", short: "Mi" },
  { num: 4, label: "Jueves",    short: "Ju" },
  { num: 5, label: "Viernes",   short: "Vi" },
  { num: 6, label: "Sábado",    short: "Sa" },
  { num: 7, label: "Domingo",   short: "Do" },
];

export const DEFAULT_APERTURA = "09:00";
export const DEFAULT_CIERRE   = "18:00";

function buildDefaultSchedule(dias: number[]): Record<number, DaySchedule> {
  return Object.fromEntries(dias.map((d) => [d, { apertura: DEFAULT_APERTURA, cierre: DEFAULT_CIERRE }]));
}

export function useProviderProfilePage() {
  const { user } = useAuth();
  const [profile, setProfile] = useState<ProviderProfile | null>(null);
  const [form, setForm] = useState({
    nombreLocal: "",
    transferAlias: "",
    diasAtencion: [1, 2, 3, 4, 5] as number[],
    horariosPorDia: buildDefaultSchedule([1, 2, 3, 4, 5]) as Record<number, DaySchedule>,
  });
  const [saving, setSaving] = useState(false);
  const [saved,  setSaved]  = useState(false);
  const [error,  setError]  = useState("");

  useEffect(() => {
    api.get<ProviderProfile>("/profile").then((data) => {
      setProfile(data);
      const dias = data.diasAtencion ?? [1, 2, 3, 4, 5];
      const horariosPorDia: Record<number, DaySchedule> = data.horariosPorDia
        ? Object.fromEntries(Object.entries(data.horariosPorDia).map(([k, v]) => [Number(k), v]))
        : buildDefaultSchedule(dias);
      dias.forEach((d) => {
        if (!horariosPorDia[d]) {
          horariosPorDia[d] = { apertura: data.horarioApertura ?? DEFAULT_APERTURA, cierre: data.horarioCierre ?? DEFAULT_CIERRE };
        }
      });
      setForm({ nombreLocal: data.nombreLocal ?? "", transferAlias: data.transferAlias ?? "", diasAtencion: dias, horariosPorDia });
    });
  }, []);

  const toggleDia = (num: number) => {
    setForm((prev) => {
      const activo = prev.diasAtencion.includes(num);
      const nuevasDias = activo
        ? prev.diasAtencion.filter((d) => d !== num)
        : [...prev.diasAtencion, num].sort((a, b) => a - b);
      const nuevosHorarios = { ...prev.horariosPorDia };
      if (!activo && !nuevosHorarios[num]) {
        nuevosHorarios[num] = { apertura: DEFAULT_APERTURA, cierre: DEFAULT_CIERRE };
      }
      return { ...prev, diasAtencion: nuevasDias, horariosPorDia: nuevosHorarios };
    });
  };

  const setDaySchedule = (dia: number, field: keyof DaySchedule, value: string) => {
    setForm((prev) => ({
      ...prev,
      horariosPorDia: { ...prev.horariosPorDia, [dia]: { ...prev.horariosPorDia[dia], [field]: value } },
    }));
  };

  const handleSave = async () => {
    setSaving(true);
    setError("");
    setSaved(false);

    if (!form.transferAlias || form.transferAlias.trim() === "") {
      setError("El Alias de transferencia es obligatorio.");
      setSaving(false);
      return;
    }
    if (form.transferAlias.length > 20) {
      setError("El Alias no puede exceder los 20 caracteres.");
      setSaving(false);
      return;
    }
    if (!/^[a-zA-Z0-9.-]+$/.test(form.transferAlias)) {
      setError("El Alias tiene un formato inválido. Solo puede contener letras, números, puntos y guiones.");
      setSaving(false);
      return;
    }
    for (const d of form.diasAtencion) {
      const h = form.horariosPorDia[d];
      if (h && h.cierre <= h.apertura) {
        setError(`El horario de cierre del ${DIAS.find((x) => x.num === d)?.label} debe ser posterior al de apertura.`);
        setSaving(false);
        return;
      }
    }

    try {
      const horariosFiltrados = Object.fromEntries(
        form.diasAtencion.filter((d) => form.horariosPorDia[d]).map((d) => [d, form.horariosPorDia[d]])
      );
      const updated = await api.put<ProviderProfile>("/profile", {
        nombreLocal: form.nombreLocal,
        transferAlias: form.transferAlias.trim(),
        diasAtencion: form.diasAtencion,
        horariosPorDia: horariosFiltrados,
      });
      setProfile(updated);
      setSaved(true);
      setTimeout(() => setSaved(false), 3000);
    } catch {
      setError("No se pudo guardar el perfil.");
    } finally {
      setSaving(false);
    }
  };

  const diasLabel = () => {
    if (form.diasAtencion.length === 0) return "Sin días configurados";
    return form.diasAtencion.map((d) => DIAS.find((x) => x.num === d)?.short ?? "").join(" · ");
  };

  return {
    user,
    profile,
    form,
    setForm,
    saving,
    saved,
    error,
    diasLabel,
    toggleDia,
    setDaySchedule,
    handleSave,
  };
}

export type UseProviderProfilePageReturn = ReturnType<typeof useProviderProfilePage>;
