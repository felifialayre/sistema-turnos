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
import { DayGrid } from "../../components/AgendaComponents/DayGrid";
import NotificationToasts from "../../components/Layout/NotificationToasts";
import type { NotificationToast } from "../../components/Layout/useNotificationsWatcher";
import { MonthGrid } from "../../components/AgendaComponents/MonthGrid";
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
  const monthEnd = useMemo(() => {
    const last = new Date(monthStart.getFullYear(), monthStart.getMonth() + 1, 0);
    return last;
  }, [monthStart]);

  const dataRangeStart = vista === "mes" ? monthStart : vista === "dia" ? selectedDay : weekStart;
  const dataRangeEnd = vista === "mes" ? monthEnd : vista === "dia" ? selectedDay : weekEnd;
  const weekDays = useMemo(() => Array.from({ length: 7 }, (_, i) => addDays(weekStart, i)), [weekStart]);

  useEffect(() => {
    servicesApi
      .list()
      .then((response) => setServices(response.content.filter((service) => service.active)))
      .catch(() => setServices([]));
  }, []);

  const { employees, employeeServiceIds, employeeAvailability } = useEmployeesAgenda(hasEmployees);

  const employeeColorMap = useMemo(() => {
    const map = new Map<number | null, number>();
    map.set(null, 0);
    employees.forEach((employee, index) => map.set(Number(employee.id), (index + 1) % BLOCK_COLORS.length));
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

  const selectedServiceId = appointmentForm.form.catalogServiceId ? String(appointmentForm.form.catalogServiceId) : "";
  const selectedDayOfWeek = appointmentForm.form.date ? new Date(appointmentForm.form.date + "T00:00:00").getDay() || 7 : null;

  const employeesForSelectedService = selectedServiceId
    ? employees.filter((employee) => {
        if (!employeeServiceIds[String(employee.id)]?.includes(selectedServiceId)) return false;
        if (!selectedDayOfWeek) return true;
        const selectedJsDay = selectedDayOfWeek === 7 ? 0 : selectedDayOfWeek;
        if (activeDays.length > 0 && !activeDays.includes(selectedJsDay)) return false;
        return employeeAvailability[String(employee.id)]?.some((config) => config.dayOfWeek === selectedDayOfWeek && config.active);
      })
    : [];

  useEffect(() => {
    if (!appointmentForm.assignedTo || !selectedServiceId) return;
    if (employeesForSelectedService.some((employee) => String(employee.id) === appointmentForm.assignedTo)) return;
    appointmentForm.setAssignedTo("");
    appointmentForm.handleFormChange("employeeId", undefined);
  }, [appointmentForm.assignedTo, employeesForSelectedService, selectedServiceId]); // eslint-disable-line react-hooks/exhaustive-deps

  const block = useBlockDay({
    blockedDetailsByDate,
    blockedRangesByDate,
    onChanged: reloadWeek,
  });

  useEffect(() => {
    if (!openBlockedInfo) return;
    const close = () => setOpenBlockedInfo(null);
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") close();
    };
    document.addEventListener("click", close);
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("click", close);
      document.removeEventListener("keydown", onKey);
    };
  }, [openBlockedInfo]);

  const filteredAppointments = appointments
    .filter((appointment) => {
      if (selectedEmployeeFilter === "todos") return true;
      if (selectedEmployeeFilter === "prestador") return !appointment.employeeId;
      return String(appointment.employeeId) === selectedEmployeeFilter;
    })
    .filter((appointment) => {
      if (selectedServiceFilter === "todos") return true;
      return String(appointment.catalogServiceId) === selectedServiceFilter;
    });

  let minHour = 7;
  let maxHour = 19;
  filteredAppointments.forEach((appointment) => {
    const startHour = parseInt(appointment.startTime.split(":")[0], 10);
    const endHour = parseInt(appointment.endTime.split(":")[0], 10);
    const endMinute = parseInt(appointment.endTime.split(":")[1], 10);
    if (startHour < minHour) minHour = startHour;
    const roundedEndHour = endMinute > 0 ? endHour + 1 : endHour;
    if (roundedEndHour > maxHour) maxHour = roundedEndHour;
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
      const config = availability.find((availabilityConfig) => availabilityConfig.dayOfWeek === backendDay);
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
      setAppointments((previousAppointments) =>
        previousAppointments.filter((appointment) => appointment.id !== selectedAppointment.id),
      );

      if (notifyClient) {
        if (response.notified) {
          setCancelToast({
            id: `cancel-${Date.now()}`,
            title: "Turno cancelado",
            body: "Cliente notificado por Telegram.",
          });
        } else {
          setCancelToast({
            id: `cancel-${Date.now()}`,
            title: "Turno cancelado",
            body: "No se pudo notificar al cliente.",
          });
        }
      } else {
        setCancelToast({
          id: `cancel-${Date.now()}`,
          title: "Turno cancelado",
          body: "El turno se canceló correctamente (sin notificar).",
        });
      }

    } catch {
      setCancelToast({
        id: `cancel-${Date.now()}`,
        title: "Error",
        body: "No se pudo cancelar el turno.",
      });
    } finally {
      setCancelling(false);
    }
  };

  return (
    <div className="container-fluid p-0">
      <NotificationToasts
        toasts={[
          ...(block.blockToast ? [block.blockToast] : []),
          ...(cancelToast ? [cancelToast] : []),
        ]}
        onDismiss={(id) => {
          if (block.blockToast?.id === id) block.dismissBlockToast();
          if (cancelToast?.id === id) setCancelToast(null);
        }}
      />
      <div className="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
        <div>
          <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
            Agenda
          </h1>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            Visualizá y gestioná todos tus turnos por día, semana o mes. Podés crear turnos manuales, cancelar existentes y bloquear días u horarios.
          </p>
        </div>
        <button className="btn-teal" style={{ whiteSpace: "nowrap" }} onClick={() => appointmentForm.setShowForm(true)}>
          + Nuevo turno
        </button>
      </div>

      <WeekToolbar
        weekStart={weekStart}
        weekEnd={weekEnd}
        selectedDay={selectedDay}
        monthStart={monthStart}
        vista={vista}
        setVista={setVista}
        setWeekStart={setWeekStart}
        setSelectedDay={setSelectedDay}
        setMonthStart={setMonthStart}
        jumpToToday={() => { setWeekStart(getWeekStart(TODAY)); setSelectedDay(new Date(TODAY)); setMonthStart(new Date(TODAY.getFullYear(), TODAY.getMonth(), 1)); }}
        hasEmployees={hasEmployees}
        employees={employees}
        employeeFilter={selectedEmployeeFilter}
        setEmployeeFilter={setSelectedEmployeeFilter}
        services={services}
        serviceFilter={selectedServiceFilter}
        setServiceFilter={setSelectedServiceFilter}
      />

      {error && <Alert variant="danger">{error}</Alert>}

      {vista === "mes" ? <MonthGrid
        monthStart={monthStart}
        filteredAppointments={filteredAppointments}
        blockedDays={blockedDays}
        blockedDetailsByDate={blockedDetailsByDate}
        employeeColorMap={employeeColorMap}
        loading={loading}
        onSelectDay={(day) => { setSelectedDay(day); setVista("dia"); }}
      /> : vista === "semana" ? <CalendarGrid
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
        onSelectAppointment={setSelectedAppointment}
        onSelectDay={(day) => { setSelectedDay(day); setVista("dia"); }}
        minHour={minHour}
        maxHour={maxHour}
      /> : <DayGrid
        day={selectedDay}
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
        onSelectAppointment={setSelectedAppointment}
        minHour={minHour}
        maxHour={maxHour}
      />}

      <AppointmentDetailModal
        appointment={selectedAppointment}
        providerName={user?.nombre ?? ""}
        cancelConfirm={cancelConfirm}
        cancelling={cancelling}
        setCancelConfirm={setCancelConfirm}
        onClose={() => {
          setSelectedAppointment(null);
          setCancelConfirm(false);
        }}
        onCancel={handleCancel}
      />

      <NewAppointmentModal
        show={appointmentForm.showForm}
        hasEmployees={hasEmployees}
        services={services}
        employeesForSelectedService={employeesForSelectedService}
        form={appointmentForm.form}
        assignedTo={appointmentForm.assignedTo}
        touched={appointmentForm.touched}
        formError={appointmentForm.formError}
        saving={appointmentForm.saving}
        availableSlots={availableSlots}
        loadingSlots={loadingSlots}
        isDateDisabled={isDateDisabled}
        onClose={appointmentForm.close}
        onChange={appointmentForm.handleFormChange}
        onServiceChange={appointmentForm.handleServiceChange}
        onAssignedToChange={(val) => {
          appointmentForm.setAssignedTo(val);
          appointmentForm.handleFormChange("employeeId", val !== "" ? Number(val) : undefined);
        }}
        onSubmit={() => appointmentForm.submit(availableSlots.length)}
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
