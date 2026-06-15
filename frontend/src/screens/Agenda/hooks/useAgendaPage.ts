import { useCallback, useEffect, useMemo, useState } from "react";

import { useAuth } from "@/models/auth/AuthContext";
import { type Appointment, appointmentsApi } from "@/services/appointmentsApi";
import { servicesApi } from "@/services/servicesApi";
import type { Service } from "@/services/types";

import type { NotificationToast } from "../../../components/Layout/useNotificationsWatcher";
import { TODAY, addDays, getWeekStart, toDateString } from "../../../components/AgendaComponents/utils/date";
import { BLOCK_COLORS } from "../../../components/AgendaComponents/utils/layout";
import { useAppointmentForm } from "./useAppointmentForm";
import { useAvailableSlots } from "./useAvailableSlots";
import { useBlockDay } from "./useBlockDay";
import { useEmployeesAgenda } from "./useEmployeesAgenda";
import { useWeekData } from "./useWeekData";

export function useAgendaPage() {
  const { user } = useAuth();
  const hasEmployees = user?.hasEmployees ?? false;

  const [services, setServices] = useState<Service[]>([]);
  const [weekStart, setWeekStart] = useState<Date>(() => getWeekStart(TODAY));
  const [selectedEmployeeFilter, setSelectedEmployeeFilter] = useState<string>("todos");
  const [selectedServiceFilter, setSelectedServiceFilter] = useState<string>("todos");
  const [selectedAppointment, setSelectedAppointment] = useState<Appointment | null>(null);
  const [cancelling, setCancelling] = useState(false);
  const [cancelConfirm, setCancelConfirm] = useState(false);
  const [cancelToast, setCancelToast] = useState<NotificationToast | null>(null);
  const [openBlockedInfo, setOpenBlockedInfo] = useState<string | null>(null);
  const [vista, setVista] = useState<"dia" | "semana" | "mes">("semana");
  const [selectedDay, setSelectedDay] = useState<Date>(() => new Date(TODAY));
  const [monthStart, setMonthStart] = useState<Date>(() => new Date(TODAY.getFullYear(), TODAY.getMonth(), 1));

  const weekEnd = useMemo(() => addDays(weekStart, 6), [weekStart]);
  const monthEnd = useMemo(
    () => new Date(monthStart.getFullYear(), monthStart.getMonth() + 1, 0),
    [monthStart],
  );
  const weekDays = useMemo(() => Array.from({ length: 7 }, (_, i) => addDays(weekStart, i)), [weekStart]);

  const dataRangeStart = vista === "mes" ? monthStart : vista === "dia" ? selectedDay : weekStart;
  const dataRangeEnd = vista === "mes" ? monthEnd : vista === "dia" ? selectedDay : weekEnd;

  useEffect(() => {
    servicesApi
      .list()
      .then((response) => setServices(response.content.filter((s) => s.active)))
      .catch(() => setServices([]));
  }, []);

  useEffect(() => {
    if (!openBlockedInfo) return;
    const close = () => setOpenBlockedInfo(null);
    const onKey = (e: KeyboardEvent) => { if (e.key === "Escape") close(); };
    document.addEventListener("click", close);
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("click", close);
      document.removeEventListener("keydown", onKey);
    };
  }, [openBlockedInfo]);

  const { employees, employeeServiceIds, employeeAvailability } = useEmployeesAgenda(hasEmployees);

  const employeeColorMap = useMemo(() => {
    const map = new Map<number | null, number>();
    map.set(null, 0);
    employees.forEach((emp, i) => map.set(Number(emp.id), (i + 1) % BLOCK_COLORS.length));
    return map;
  }, [employees]);

  const {
    appointments,
    setAppointments,
    blockedDays,
    blockedRangesByDate,
    blockedDetailsByDate,
    loading,
    error,
    reload: reloadWeek,
  } = useWeekData(dataRangeStart, dataRangeEnd, selectedEmployeeFilter);

  const appointmentForm = useAppointmentForm(hasEmployees, () => {
    appointmentsApi.getByRange(toDateString(weekStart), toDateString(weekEnd)).then(setAppointments);
  });

  const handleFirstSlot = useCallback(
    (slot: string) => appointmentForm.handleFormChange("startTime", slot + ":00"),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [],
  );

  const { activeDays, availableSlots, loadingSlots } = useAvailableSlots({
    catalogServiceId: appointmentForm.form.catalogServiceId,
    date: appointmentForm.form.date,
    assignedTo: appointmentForm.assignedTo,
    hasEmployees,
    employees,
    employeeServiceIds,
    employeeAvailability,
    onFirstSlot: handleFirstSlot,
  });

  const selectedServiceId = appointmentForm.form.catalogServiceId
    ? String(appointmentForm.form.catalogServiceId)
    : "";
  const selectedDayOfWeek = appointmentForm.form.date
    ? new Date(appointmentForm.form.date + "T00:00:00").getDay() || 7
    : null;

  const employeesForSelectedService = selectedServiceId
    ? employees.filter((emp) => {
        if (!employeeServiceIds[String(emp.id)]?.includes(selectedServiceId)) return false;
        if (!selectedDayOfWeek) return true;
        const jsDay = selectedDayOfWeek === 7 ? 0 : selectedDayOfWeek;
        if (activeDays.length > 0 && !activeDays.includes(jsDay)) return false;
        return employeeAvailability[String(emp.id)]?.some(
          (c) => c.dayOfWeek === selectedDayOfWeek && c.active,
        );
      })
    : [];

  useEffect(() => {
    if (!appointmentForm.assignedTo || !selectedServiceId) return;
    if (employeesForSelectedService.some((e) => String(e.id) === appointmentForm.assignedTo)) return;
    appointmentForm.setAssignedTo("");
    appointmentForm.handleFormChange("employeeId", undefined);
  }, [appointmentForm.assignedTo, employeesForSelectedService, selectedServiceId]); // eslint-disable-line react-hooks/exhaustive-deps

  const block = useBlockDay({ blockedDetailsByDate, blockedRangesByDate, onChanged: reloadWeek });

  const filteredAppointments = appointments
    .filter((a) => {
      if (selectedEmployeeFilter === "todos") return true;
      if (selectedEmployeeFilter === "prestador") return !a.employeeId;
      return String(a.employeeId) === selectedEmployeeFilter;
    })
    .filter((a) => {
      if (selectedServiceFilter === "todos") return true;
      return String(a.catalogServiceId) === selectedServiceFilter;
    });

  let minHour = 7;
  let maxHour = 19;
  filteredAppointments.forEach((a) => {
    const startHour = parseInt(a.startTime.split(":")[0], 10);
    const endHour = parseInt(a.endTime.split(":")[0], 10);
    const endMinute = parseInt(a.endTime.split(":")[1], 10);
    if (startHour < minHour) minHour = startHour;
    const rounded = endMinute > 0 ? endHour + 1 : endHour;
    if (rounded > maxHour) maxHour = rounded;
  });

  const isDateDisabled = (date: Date) => {
    if (date < TODAY) return true;
    if (blockedDays.has(toDateString(date))) return true;
    if (!appointmentForm.form.catalogServiceId) return false;
    const jsDay = date.getDay();
    if (activeDays.length > 0 && !activeDays.includes(jsDay)) return true;
    if (appointmentForm.assignedTo) {
      const availability = employeeAvailability[appointmentForm.assignedTo];
      if (!availability) return true;
      const backendDay = jsDay === 0 ? 7 : jsDay;
      const config = availability.find((c) => c.dayOfWeek === backendDay);
      return !config?.active;
    }
    return false;
  };

  const handleCancel = async (notifyClient: boolean) => {
    if (!selectedAppointment) return;
    setCancelling(true);
    try {
      const response = await appointmentsApi.cancel(selectedAppointment.id, notifyClient);
      setSelectedAppointment(null);
      setCancelConfirm(false);
      setAppointments((prev) => prev.filter((a) => a.id !== selectedAppointment.id));

      if (notifyClient) {
        setCancelToast({
          id: `cancel-${Date.now()}`,
          title: "Turno cancelado",
          body: response.notified ? "Cliente notificado por Telegram." : "No se pudo notificar al cliente.",
        });
      } else {
        setCancelToast({
          id: `cancel-${Date.now()}`,
          title: "Turno cancelado",
          body: "El turno se canceló correctamente (sin notificar).",
        });
      }
    } catch {
      setCancelToast({ id: `cancel-${Date.now()}`, title: "Error", body: "No se pudo cancelar el turno." });
    } finally {
      setCancelling(false);
    }
  };

  const jumpToToday = () => {
    setWeekStart(getWeekStart(TODAY));
    setSelectedDay(new Date(TODAY));
    setMonthStart(new Date(TODAY.getFullYear(), TODAY.getMonth(), 1));
  };

  return {
    user,
    hasEmployees,
    services,
    weekStart,
    setWeekStart,
    weekEnd,
    weekDays,
    selectedDay,
    setSelectedDay,
    monthStart,
    setMonthStart,
    vista,
    setVista,
    selectedEmployeeFilter,
    setSelectedEmployeeFilter,
    selectedServiceFilter,
    setSelectedServiceFilter,
    selectedAppointment,
    setSelectedAppointment,
    cancelling,
    cancelConfirm,
    setCancelConfirm,
    cancelToast,
    setCancelToast,
    openBlockedInfo,
    setOpenBlockedInfo,
    employees,
    employeeColorMap,
    filteredAppointments,
    blockedDays,
    blockedRangesByDate,
    blockedDetailsByDate,
    loading,
    error,
    minHour,
    maxHour,
    appointmentForm,
    employeesForSelectedService,
    availableSlots,
    loadingSlots,
    isDateDisabled,
    handleCancel,
    jumpToToday,
    block,
  };
}

export type UseAgendaPageReturn = ReturnType<typeof useAgendaPage>;
