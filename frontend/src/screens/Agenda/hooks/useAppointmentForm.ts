import { useState } from "react";

import { type AppointmentCreatePayload, appointmentsApi } from "@/services/appointmentsApi";
import { readPublicBookingDraft, savePublicBookingDraft } from "@/screens/PublicHome/publicBookingStorage";

const initial: AppointmentCreatePayload = {
  catalogServiceId: 0,
  employeeId: undefined,
  date: "",
  startTime: "09:00:00",
  clientName: "",
  clientLastName: "",
  clientEmail: "",
  clientPhone: "",
  internalNote: "",
};

export function useAppointmentForm(hasEmployees: boolean, onCreated: () => void) {
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState<AppointmentCreatePayload>(initial);
  const [assignedTo, setAssignedTo] = useState<string>("");
  const [touched, setTouched] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const reset = () => {
    setForm(initial);
    setAssignedTo("");
    setTouched(false);
    setFormError(null);
  };

  const close = () => {
    setShowForm(false);
    reset();
  };

  const handleFormChange = (field: keyof AppointmentCreatePayload, value: string | number | undefined) => {
    setForm((prev) => ({ ...prev, [field]: value }));
  };

  const handleServiceChange = (serviceId: number) => {
    setAssignedTo("");
    setForm((prev) => ({
      ...prev,
      catalogServiceId: serviceId,
      employeeId: undefined,
      date: "",
      startTime: "09:00:00",
    }));
  };

  const submit = async (availableSlotsLength: number) => {
    setTouched(true);
    setFormError(null);

    if (!form.catalogServiceId) return setFormError("Completá los campos obligatorios.");
    if (!form.clientName.trim()) return setFormError("Completá los campos obligatorios.");
    if (!form.clientEmail && !form.clientPhone) return setFormError("Completá los campos obligatorios.");
    if (availableSlotsLength === 0) return setFormError("No hay horarios disponibles para este día.");

    const draft = readPublicBookingDraft();
    const backupChatId = localStorage.getItem("temp_telegram_chat_id");
    console.log("Debug storage antes de enviar:", { draft, backupChatId });
    const finalChatId = draft.telegramChatId || (backupChatId ? Number(backupChatId) : undefined);

    const payload: AppointmentCreatePayload = {
      ...form,
      startTime: form.startTime.length === 5 ? form.startTime + ":00" : form.startTime,
      employeeId: hasEmployees ? form.employeeId : undefined,
      clientEmail: form.clientEmail || undefined,
      clientPhone: form.clientPhone || undefined,
      internalNote: form.internalNote || undefined,
      telegramChatId: finalChatId,
    };

    setSaving(true);
    try {
      await appointmentsApi.create(payload);

      localStorage.removeItem("temp_telegram_chat_id");
      savePublicBookingDraft({ telegramChatId: undefined });

      onCreated();
      setShowForm(false);
      reset();
    } catch (err) {
      setFormError(err instanceof Error ? err.message : "Error al crear el turno.");
    } finally {
      setSaving(false);
    }
  };

  return {
    showForm,
    setShowForm,
    form,
    assignedTo,
    setAssignedTo,
    touched,
    formError,
    saving,
    handleFormChange,
    handleServiceChange,
    submit,
    close,
  };
}
