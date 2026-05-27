import { Alert } from "react-bootstrap";
import DatePicker from "react-datepicker";

import type { AppointmentCreatePayload } from "@/services/appointmentsApi";
import type { Employee, Service } from "@/services/types";

import { EmployeePicker } from "./pickers/EmployeePicker";
import { ServicePicker } from "./pickers/ServicePicker";
import { SlotPicker } from "./pickers/SlotPicker";
import { TODAY, toDateString } from "./utils/date";

interface Props {
  show: boolean;
  hasEmployees: boolean;
  services: Service[];
  employeesForSelectedService: Employee[];
  form: AppointmentCreatePayload;
  assignedTo: string;
  touched: boolean;
  formError: string | null;
  saving: boolean;
  availableSlots: string[];
  loadingSlots: boolean;
  isDateDisabled: (d: Date) => boolean;
  onClose: () => void;
  onChange: (field: keyof AppointmentCreatePayload, value: string | number | undefined) => void;
  onServiceChange: (id: number) => void;
  onAssignedToChange: (val: string) => void;
  onSubmit: () => void;
}

export function NewAppointmentModal({
  show,
  hasEmployees,
  services,
  employeesForSelectedService,
  form,
  assignedTo,
  touched,
  formError,
  saving,
  availableSlots,
  loadingSlots,
  isDateDisabled,
  onClose,
  onChange,
  onServiceChange,
  onAssignedToChange,
  onSubmit,
}: Props) {
  if (!show) return null;

  const selectedService = services.find((s) => String(s.id) === String(form.catalogServiceId));

  return (
    <div
      style={{
        position: "fixed",
        inset: 0,
        background: "rgba(0,0,0,.4)",
        zIndex: 1000,
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        overflowY: "auto",
        padding: "20px 0",
      }}
    >
      <div
        className="card-soft p-4"
        style={{ width: "100%", maxWidth: 480, background: "#fff", borderRadius: 16, margin: "auto" }}
      >
        <div className="d-flex justify-content-between align-items-center mb-3">
          <h5 className="mb-0 fw-bold" style={{ color: "var(--navy-900)" }}>
            Nuevo turno
          </h5>
          <button
            onClick={onClose}
            style={{
              background: "none",
              border: "none",
              fontSize: 20,
              cursor: "pointer",
              color: "var(--gray-400)",
            }}
          >
            ×
          </button>
        </div>

        {formError && (
          <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
            {formError}
          </Alert>
        )}

        <div className="mb-3">
          <label className="form-label fw-medium" style={{ fontSize: 12 }}>
            Servicio *
          </label>
          {services.length === 0 ? (
            <div className="form-control text-muted" style={{ fontSize: 13 }}>
              No tenés servicios activos creados
            </div>
          ) : (
            <ServicePicker
              services={services.map((s) => ({
                id: String(s.id),
                name: s.name,
                durationMinutes: s.durationMinutes,
              }))}
              value={form.catalogServiceId ? String(form.catalogServiceId) : ""}
              onChange={(v) => onServiceChange(Number(v))}
              isInvalid={touched && !form.catalogServiceId}
            />
          )}
        </div>

        {hasEmployees && (
          <div className="mb-3">
            <label className="form-label fw-medium" style={{ fontSize: 12 }}>
              Asignar a <span style={{ color: "var(--gray-400)", fontWeight: 400 }}>(opcional)</span>
            </label>
            <EmployeePicker
              options={[
                {
                  value: "",
                  label: form.catalogServiceId ? "Cualquier empleado disponible" : "Seleccioná un servicio",
                },
                ...employeesForSelectedService.map((e) => ({
                  value: String(e.id),
                  label: e.providerProfile ? `${e.name} (yo)` : e.name,
                })),
              ]}
              value={assignedTo}
              onChange={onAssignedToChange}
              disabled={!form.catalogServiceId}
            />
            {!!form.catalogServiceId && employeesForSelectedService.length === 0 && (
              <div style={{ fontSize: 11, color: "var(--gray-400)", marginTop: 2 }}>
                No hay empleados asignados a este servicio.
              </div>
            )}
          </div>
        )}

        <div className="row g-2 mb-3">
          <div className="col-6">
            <label className="form-label fw-medium" style={{ fontSize: 12 }}>
              Fecha *
            </label>
            <DatePicker
              selected={form.date ? new Date(form.date + "T00:00:00") : null}
              onChange={(d: Date | null) => {
                if (d) onChange("date", toDateString(d));
              }}
              filterDate={(d) => !isDateDisabled(d)}
              minDate={TODAY}
              dateFormat="dd/MM/yyyy"
              className={`form-control ${touched && !form.date ? "is-invalid" : ""}`}
              placeholderText="Seleccioná una fecha"
              onKeyDown={(e) => e.preventDefault()}
              autoComplete="new-password"
              disabled={!form.catalogServiceId}
            />
            {!form.catalogServiceId && (
              <div style={{ fontSize: 11, color: "var(--gray-400)", marginTop: 2 }}>Seleccioná un servicio</div>
            )}
          </div>
          <div className="col-6">
            <label className="form-label fw-medium" style={{ fontSize: 12 }}>
              Horario *
            </label>
            {loadingSlots ? (
              <div className="form-control text-muted" style={{ fontSize: 13 }}>
                Cargando slots...
              </div>
            ) : availableSlots.length > 0 ? (
              <SlotPicker
                slots={availableSlots}
                value={form.startTime.slice(0, 5)}
                onChange={(s) => onChange("startTime", s + ":00")}
              />
            ) : form.catalogServiceId ? (
              !form.date ? (
                <div className="form-control text-muted" style={{ fontSize: 12 }}>
                  Seleccioná una fecha
                </div>
              ) : (
                <div className={`form-control ${touched ? "is-invalid" : "text-danger"}`} style={{ fontSize: 12 }}>
                  Sin horarios disponibles
                </div>
              )
            ) : (
              <div className="form-control text-muted" style={{ fontSize: 12 }}>
                Seleccioná un servicio
              </div>
            )}
          </div>
        </div>

        <div className="row g-2 mb-3">
          <div className="col-6">
            <label className="form-label fw-medium" style={{ fontSize: 12 }}>
              Nombre *
            </label>
            <input
              type="text"
              className={`form-control ${touched && !form.clientName.trim() ? "is-invalid" : ""}`}
              placeholder="Juan"
              value={form.clientName}
              autoComplete="new-password"
              onChange={(e) => onChange("clientName", e.target.value)}
            />
          </div>
          <div className="col-6">
            <label className="form-label fw-medium" style={{ fontSize: 12 }}>
              Apellido
            </label>
            <input
              type="text"
              className="form-control"
              placeholder="Pérez"
              value={form.clientLastName ?? ""}
              autoComplete="new-password"
              onChange={(e) => onChange("clientLastName", e.target.value)}
            />
          </div>
        </div>

        <div className="row g-2 mb-3">
          <div className="col-6">
            <label className="form-label fw-medium" style={{ fontSize: 12 }}>
              Email *
            </label>
            <input
              type="email"
              className={`form-control ${touched && !form.clientEmail && !form.clientPhone ? "is-invalid" : ""}`}
              placeholder="cliente@mail.com"
              value={form.clientEmail}
              autoComplete="new-password"
              onChange={(e) => onChange("clientEmail", e.target.value)}
            />
          </div>
          <div className="col-6">
            <label className="form-label fw-medium" style={{ fontSize: 12 }}>
              Teléfono *
            </label>
            <input
              type="tel"
              className={`form-control ${touched && !form.clientEmail && !form.clientPhone ? "is-invalid" : ""}`}
              placeholder="11 1234-5678"
              value={form.clientPhone}
              autoComplete="new-password"
              onChange={(e) => onChange("clientPhone", e.target.value)}
            />
          </div>
        </div>

        <div className="mb-4">
          <label className="form-label fw-medium" style={{ fontSize: 12 }}>
            Nota interna (opcional)
          </label>
          <textarea
            className="form-control"
            rows={2}
            placeholder="Ej: cliente sin teléfono, pago en efectivo..."
            value={form.internalNote}
            autoComplete="off"
            onChange={(e) => onChange("internalNote", e.target.value)}
          />
        </div>

        {selectedService?.depositRequired && selectedService.depositAmount && (
          <div
            style={{
              background: "var(--teal-50, #f0fdfa)",
              border: "1px solid var(--teal-200, #99f6e4)",
              borderRadius: 8,
              padding: "10px 14px",
              marginBottom: 16,
              fontSize: 13,
            }}
          >
            💳{" "}
            <b>
              Este servicio requiere una seña de $
              {Number(selectedService.depositAmount).toLocaleString("es-AR", { minimumFractionDigits: 2 })}
            </b>{" "}
            <span style={{ color: "var(--gray-500)" }}>
              ({selectedService.depositRefundable ? "reembolsable" : "no reembolsable"})
            </span>
          </div>
        )}

        <div className="d-flex justify-content-end gap-2">
          <button className="btn btn-outline-secondary" onClick={onClose} disabled={saving}>
            Cancelar
          </button>
          <button className="btn-teal" onClick={onSubmit} disabled={saving}>
            {saving ? "Guardando..." : "Guardar turno"}
          </button>
        </div>
      </div>
    </div>
  );
}
