import { Alert } from "react-bootstrap";
import "react-datepicker/dist/react-datepicker.css";

import { AppointmentDetailModal } from "../../components/AgendaComponents/AppointmentDetailModal";
import { BlockDayModal } from "../../components/AgendaComponents/BlockDayModal";
import { CalendarGrid } from "../../components/AgendaComponents/CalendarGrid";
import { DayGrid } from "../../components/AgendaComponents/DayGrid";
import NotificationToasts from "../../components/Layout/NotificationToasts";
import { MonthGrid } from "../../components/AgendaComponents/MonthGrid";
import { NewAppointmentModal } from "../../components/AgendaComponents/NewAppointmentModal";
import { WeekToolbar } from "../../components/AgendaComponents/WeekToolbar";

import type { UseAgendaPageReturn } from "./hooks/useAgendaPage";

export default function AgendaView({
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
}: UseAgendaPageReturn) {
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
        jumpToToday={jumpToToday}
        hasEmployees={hasEmployees}
        employees={employees}
        employeeFilter={selectedEmployeeFilter}
        setEmployeeFilter={setSelectedEmployeeFilter}
        services={services}
        serviceFilter={selectedServiceFilter}
        setServiceFilter={setSelectedServiceFilter}
      />

      {error && <Alert variant="danger">{error}</Alert>}

      {vista === "mes" ? (
        <MonthGrid
          monthStart={monthStart}
          filteredAppointments={filteredAppointments}
          blockedDays={blockedDays}
          blockedDetailsByDate={blockedDetailsByDate}
          employeeColorMap={employeeColorMap}
          loading={loading}
          onSelectDay={(day) => { setSelectedDay(day); setVista("dia"); }}
        />
      ) : vista === "semana" ? (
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
          onSelectAppointment={setSelectedAppointment}
          onSelectDay={(day) => { setSelectedDay(day); setVista("dia"); }}
          minHour={minHour}
          maxHour={maxHour}
        />
      ) : (
        <DayGrid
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
        />
      )}

      <AppointmentDetailModal
        appointment={selectedAppointment}
        providerName={user?.nombre ?? ""}
        cancelConfirm={cancelConfirm}
        cancelling={cancelling}
        setCancelConfirm={setCancelConfirm}
        onClose={() => { setSelectedAppointment(null); setCancelConfirm(false); }}
        onCancel={(notify) => void handleCancel(notify)}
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
