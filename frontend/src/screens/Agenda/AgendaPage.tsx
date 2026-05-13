import { useCallback, useEffect, useMemo, useState } from "react";
import { Alert } from "react-bootstrap";
import "react-datepicker/dist/react-datepicker.css";

import { useAuth } from "@/models/auth/AuthContext";
import { type Appointment, appointmentsApi } from "@/services/appointmentsApi";
import { servicesApi } from "@/services/servicesApi";
import type { Service } from "@/services/types";

import { AppointmentDetailModal } from "../../components/AgendaComponents/AppointmentDetailModal";
import { BlockDayModal } from "../../components/AgendaComponents/BlockDayModal";
import { CalendarGrid } from "../../components/AgendaComponents/CalendarGrid";
import { NewAppointmentModal } from "../../components/AgendaComponents/NewAppointmentModal";
import { WeekToolbar } from "../../components/AgendaComponents/WeekToolbar";
import { TODAY, addDays, getWeekStart, toDateString } from "../../components/AgendaComponents/utils/date";
import { BLOCK_COLORS } from "../../components/AgendaComponents/utils/layout";
import { useAppointmentForm } from "./hooks/useAppointmentForm";
import { useAvailableSlots } from "./hooks/useAvailableSlots";
import { useBlockDay } from "./hooks/useBlockDay";
import { useEmployeesAgenda } from "./hooks/useEmployeesAgenda";
import { useWeekData } from "./hooks/useWeekData";

export default function AgendaPage() {
  const { user } = useAuth();
  const hasEmployees = user?.hasEmployees ?? false;

  const [services, setServices] = useState<Service[]>([]);
  const [weekStart, setWeekStart] = useState<Date>(() => getWeekStart(TODAY));
  const [selectedEmployeeFilter, setSelectedEmployeeFilter] = useState<string>("todos");
  const [selectedAppt, setSelectedAppt] = useState<Appointment | null>(null);
  const [cancelling, setCancelling] = useState(false);
  const [cancelConfirm, setCancelConfirm] = useState(false);
  const [openBlockedInfo, setOpenBlockedInfo] = useState<string | null>(null);

  const weekEnd = useMemo(() => addDays(weekStart, 6), [weekStart]);
  const weekDays = useMemo(() => Array.from({ length: 7 }, (_, i) => addDays(weekStart, i)), [weekStart]);

  useEffect(() => {
    servicesApi
      .list()
      .then((res) => setServices(res.filter((s) => s.active)))
      .catch(() => setServices([]));
  }, []);

  const { employees, employeeServiceIds, employeeAvailability } = useEmployeesAgenda(hasEmployees);

  const employeeColorMap = useMemo(() => {
    const map = new Map<number | null, number>();
    map.set(null, 0);
    employees.forEach((e, i) => map.set(Number(e.id), (i + 1) % BLOCK_COLORS.length));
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
  } = useWeekData(weekStart, weekEnd, selectedEmployeeFilter);

  const appt = useAppointmentForm(hasEmployees, () => {
    appointmentsApi.getByRange(toDateString(weekStart), toDateString(weekEnd)).then(setAppointments);
  });

  const handleFirstSlot = useCallback(
    (slot: string) => appt.handleFormChange("startTime", slot + ":00"),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [],
  );

  const { activeDays, availableSlots, loadingSlots } = useAvailableSlots({
    catalogServiceId: appt.form.catalogServiceId,
    date: appt.form.date,
    assignedTo: appt.assignedTo,
    hasEmployees,
    employees,
    employeeServiceIds,
    employeeAvailability,
    onFirstSlot: handleFirstSlot,
  });

  const selectedServiceId = appt.form.catalogServiceId ? String(appt.form.catalogServiceId) : "";
  const selectedDayOfWeek = appt.form.date ? new Date(appt.form.date + "T00:00:00").getDay() || 7 : null;

  const employeesForSelectedService = selectedServiceId
    ? employees.filter((e) => {
        if (!employeeServiceIds[String(e.id)]?.includes(selectedServiceId)) return false;
        if (!selectedDayOfWeek) return true;
        const selectedJsDay = selectedDayOfWeek === 7 ? 0 : selectedDayOfWeek;
        if (activeDays.length > 0 && !activeDays.includes(selectedJsDay)) return false;
        return employeeAvailability[String(e.id)]?.some((c) => c.dayOfWeek === selectedDayOfWeek && c.active);
      })
    : [];

  useEffect(() => {
    if (!appt.assignedTo || !selectedServiceId) return;
    if (employeesForSelectedService.some((e) => String(e.id) === appt.assignedTo)) return;
    appt.setAssignedTo("");
    appt.handleFormChange("employeeId", undefined);
  }, [appt.assignedTo, employeesForSelectedService, selectedServiceId]); // eslint-disable-line react-hooks/exhaustive-deps

  const block = useBlockDay({
    blockedDetailsByDate,
    blockedRangesByDate,
    onChanged: reloadWeek,
  });

  useEffect(() => {
    if (!openBlockedInfo) return;
    const close = () => setOpenBlockedInfo(null);
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") close();
    };
    document.addEventListener("click", close);
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("click", close);
      document.removeEventListener("keydown", onKey);
    };
  }, [openBlockedInfo]);

  const filteredAppointments =
    selectedEmployeeFilter === "todos"
      ? appointments
      : selectedEmployeeFilter === "prestador"
        ? appointments.filter((a) => !a.employeeId)
        : appointments.filter((a) => String(a.employeeId) === selectedEmployeeFilter);

  let minHour = 7;
  let maxHour = 19;
  filteredAppointments.forEach((a) => {
    const startH = parseInt(a.startTime.split(":")[0], 10);
    const endH = parseInt(a.endTime.split(":")[0], 10);
    const endM = parseInt(a.endTime.split(":")[1], 10);
    if (startH < minHour) minHour = startH;
    const roundedEndH = endM > 0 ? endH + 1 : endH;
    if (roundedEndH > maxHour) maxHour = roundedEndH;
  });

  const isDateDisabled = (d: Date) => {
    if (d < TODAY) return true;
    if (blockedDays.has(toDateString(d))) return true;
    if (!appt.form.catalogServiceId) return false;

    const jsDay = d.getDay();
    if (activeDays.length > 0 && !activeDays.includes(jsDay)) return true;

    if (appt.assignedTo) {
      const availability = employeeAvailability[appt.assignedTo];
      if (!availability) return true;
      const backendDay = jsDay === 0 ? 7 : jsDay;
      const config = availability.find((c) => c.dayOfWeek === backendDay);
      return !config?.active;
    }

    return false;
  };

  const handleCancel = async () => {
    if (!selectedAppt) return;
    setCancelling(true);
    try {
      await appointmentsApi.cancel(selectedAppt.id);
      setSelectedAppt(null);
      setCancelConfirm(false);
      setAppointments((prev) => prev.filter((a) => a.id !== selectedAppt.id));
    } catch {
      alert("No se pudo cancelar el turno.");
    } finally {
      setCancelling(false);
    }
  };

  return (
    <div className="container-fluid p-0">
      <div className="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
        <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-0">
          Agenda
        </h1>
        <button className="btn-teal" style={{ whiteSpace: "nowrap" }} onClick={() => appt.setShowForm(true)}>
          + Nuevo turno
        </button>
      </div>

      <WeekToolbar
        weekStart={weekStart}
        weekEnd={weekEnd}
        setWeekStart={setWeekStart}
        jumpToToday={() => setWeekStart(getWeekStart(TODAY))}
        hasEmployees={hasEmployees}
        employees={employees}
        employeeFilter={selectedEmployeeFilter}
        setEmployeeFilter={setSelectedEmployeeFilter}
      />

      {error && <Alert variant="danger">{error}</Alert>}

      <CalendarGrid
        weekDays={weekDays}
        loading={loading}
        filteredAppointments={filteredAppointments}
        blockedDays={blockedDays}
        blockedRangesByDate={blockedRangesByDate}
        blockedDetailsByDate={blockedDetailsByDate}
        employeeColorMap={employeeColorMap}
        providerName={user?.nombre ?? ""}
        openBlockedInfo={openBlockedInfo}
        setOpenBlockedInfo={setOpenBlockedInfo}
        onOpenBlockDay={block.open}
        onSelectAppointment={setSelectedAppt}
        minHour={minHour}
        maxHour={maxHour}
      />

      <AppointmentDetailModal
        appointment={selectedAppt}
        providerName={user?.nombre ?? ""}
        cancelConfirm={cancelConfirm}
        cancelling={cancelling}
        setCancelConfirm={setCancelConfirm}
        onClose={() => {
          setSelectedAppt(null);
          setCancelConfirm(false);
        }}
        onCancel={handleCancel}
      />

      <NewAppointmentModal
        show={appt.showForm}
        hasEmployees={hasEmployees}
        services={services}
        employeesForSelectedService={employeesForSelectedService}
        form={appt.form}
        assignedTo={appt.assignedTo}
        touched={appt.touched}
        formError={appt.formError}
        saving={appt.saving}
        availableSlots={availableSlots}
        loadingSlots={loadingSlots}
        isDateDisabled={isDateDisabled}
        onClose={appt.close}
        onChange={appt.handleFormChange}
        onServiceChange={appt.handleServiceChange}
        onAssignedToChange={(val) => {
          appt.setAssignedTo(val);
          appt.handleFormChange("employeeId", val !== "" ? Number(val) : undefined);
        }}
        onSubmit={() => appt.submit(availableSlots.length)}
      />

      <BlockDayModal
        blockingDay={block.blockingDay}
        employees={employees}
        blockedDetailsByDate={blockedDetailsByDate}
        blockedRangesByDate={blockedRangesByDate}
        blockPreview={block.blockPreview}
        blockReason={block.blockReason}
        setBlockReason={block.setBlockReason}
        blockLoading={block.blockLoading}
        blockError={block.blockError}
        blockMode={block.blockMode}
        setBlockMode={block.setBlockMode}
        blockTab={block.blockTab}
        setBlockTab={block.setBlockTab}
        rangeStart={block.rangeStart}
        setRangeStart={block.setRangeStart}
        rangeEnd={block.rangeEnd}
        setRangeEnd={block.setRangeEnd}
        selectedEmployeeId={block.selectedEmployeeId}
        setSelectedEmployeeId={block.setSelectedEmployeeId}
        onClose={block.close}
        onConfirmBlockTimeRange={block.confirmBlockTimeRange}
        onDeleteBlockedTimeRange={block.deleteBlockedTimeRange}
        onDeleteDayBlock={block.deleteDayBlock}
        onConfirmBlockDay={block.confirmBlockDay}
        onUnblockDay={block.unblockDay}
      />
    </div>
  );
}
