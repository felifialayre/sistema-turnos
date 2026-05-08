import { useEffect, useState, useRef } from "react";
import { Alert } from "react-bootstrap";
import DatePicker from "react-datepicker";
import "react-datepicker/dist/react-datepicker.css";
import { appointmentsApi, type Appointment, type AppointmentCreatePayload } from "@/services/appointmentsApi";
import { servicesApi } from "@/services/servicesApi";
import { employeesApi } from "@/services/employeesApi";
import { scheduleApi } from "@/services/scheduleApi";
import { useAuth } from "@/models/auth/AuthContext";
import type { Service, Employee } from "@/services/types";

const TODAY = new Date();
TODAY.setHours(0, 0, 0, 0);

function toDateString(d: Date): string {
  return d.toISOString().slice(0, 10);
}

function generateSlots(startTime: string, endTime: string, durationMinutes: number, pauseMinutes: number): string[] {
  const slots: string[] = [];
  const [sh, sm] = startTime.split(":").map(Number);
  const [eh, em] = endTime.split(":").map(Number);
  let current = sh * 60 + sm;
  const end = eh * 60 + em;
  while (current + durationMinutes <= end) {
    const hh = Math.floor(current / 60).toString().padStart(2, "0");
    const mm = (current % 60).toString().padStart(2, "0");
    slots.push(`${hh}:${mm}`);
    current += durationMinutes + pauseMinutes;
  }
  return slots;
}

// ── SlotPicker ────────────────────────────────────────────────────────────────
function SlotPicker({ slots, value, onChange }: { slots: string[]; value: string; onChange: (v: string) => void }) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", handler);
    return () => document.removeEventListener("mousedown", handler);
  }, []);

  return (
    <div ref={ref} style={{ position: "relative" }}>
      <div
        className="form-control d-flex justify-content-between align-items-center"
        style={{ cursor: "pointer", userSelect: "none" }}
        onClick={() => setOpen((o) => !o)}
      >
        <span>{value || "Seleccioná un horario"}</span>
        <span style={{ fontSize: 10, color: "var(--gray-400)" }}>▼</span>
      </div>
      {open && (
        <div style={{
          position: "absolute", top: "calc(100% + 4px)", left: 0, right: 0,
          background: "#fff", border: "1px solid var(--gray-200)",
          borderRadius: 8, zIndex: 2000,
          maxHeight: 5 * 40,
          overflowY: "auto",
          boxShadow: "0 4px 12px rgba(0,0,0,.1)",
        }}>
          {slots.map((s) => (
            <div key={s}
              onClick={() => { onChange(s); setOpen(false); }}
              style={{
                padding: "10px 14px",
                cursor: "pointer",
                fontSize: 14,
                background: s === value ? "var(--teal-50, #f0fdfa)" : "#fff",
                color: s === value ? "var(--teal-600)" : "var(--navy-900)",
                fontWeight: s === value ? 600 : 400,
              }}
              onMouseEnter={(e) => { if (s !== value) (e.currentTarget as HTMLDivElement).style.background = "#f8f9fa"; }}
              onMouseLeave={(e) => { if (s !== value) (e.currentTarget as HTMLDivElement).style.background = "#fff"; }}
            >
              {s}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export default function AgendaPage() {
  const { user } = useAuth();
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [services, setServices] = useState<Service[]>([]);
  const [employees, setEmployees] = useState<Employee[]>([]);
  const [date, setDate] = useState<string>(toDateString(TODAY));
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [showForm, setShowForm] = useState(false);

  const [form, setForm] = useState<AppointmentCreatePayload>({
    catalogServiceId: 0,
    employeeId: undefined,
    date: toDateString(TODAY),
    startTime: "09:00:00",
    clientName: "",
    clientEmail: "",
    clientPhone: "",
    internalNote: "",
  });
  const [assignedTo, setAssignedTo] = useState<string>("");
  const [touched, setTouched] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [availableSlots, setAvailableSlots] = useState<string[]>([]);
  const [loadingSlots, setLoadingSlots] = useState(false);
  const [activeDays, setActiveDays] = useState<number[]>([]);

  const hasEmployees = user?.hasEmployees ?? false;

  useEffect(() => {
    servicesApi.list()
      .then((res) => setServices(res.filter((s) => s.active)))
      .catch(() => setServices([]));
  }, []);

  useEffect(() => {
    if (hasEmployees) {
      employeesApi.list()
        .then((res) => setEmployees(res.filter((e) => e.active)))
        .catch(() => setEmployees([]));
    }
  }, [hasEmployees]);

  useEffect(() => {
    setLoading(true);
    setError(null);
    appointmentsApi.getByDate(date)
      .then(setAppointments)
      .catch(() => setError("Error al cargar los turnos."))
      .finally(() => setLoading(false));
  }, [date]);

  useEffect(() => {
    if (!form.catalogServiceId) {
      setAvailableSlots([]);
      setActiveDays([]);
      return;
    }
    setLoadingSlots(true);
    scheduleApi.getByService(String(form.catalogServiceId))
      .then((configs) => {
        const days = configs
          .filter((c) => c.active)
          .map((c) => (c.dayOfWeek === 7 ? 0 : c.dayOfWeek));
        setActiveDays(days);

        if (!form.date) return;
        const dayOfWeek = new Date(form.date + "T00:00:00").getDay();
        const ourDay = dayOfWeek === 0 ? 7 : dayOfWeek;
        const config = configs.find((c) => c.dayOfWeek === ourDay);
        if (!config || !config.active) {
          setAvailableSlots([]);
        } else {
          const service = services.find((s) => String(s.id) === String(form.catalogServiceId));
          const duration = service?.durationMinutes ?? 30;
          const slots = generateSlots(
            config.startTime.slice(0, 5),
            config.endTime.slice(0, 5),
            duration,
            config.pauseMinutes
          );
          appointmentsApi.getByDate(form.date).then((existing) => {
            const occupied = existing.map((a) => a.startTime.slice(0, 5));
            const free = slots.filter((s) => !occupied.includes(s));
            setAvailableSlots(free);
            if (free.length > 0) {
              setForm((f) => ({ ...f, startTime: free[0] + ":00" }));
            } else {
              setAvailableSlots([]);
            }
          });
        }
      })
      .catch(() => { setAvailableSlots([]); setActiveDays([]); })
      .finally(() => setLoadingSlots(false));
  }, [form.catalogServiceId, form.date, services]);

  const handleFormChange = (field: keyof AppointmentCreatePayload, value: string | number | undefined) => {
    setForm((prev) => ({ ...prev, [field]: value }));
  };

  const isDateDisabled = (d: Date) => {
    if (d < TODAY) return true;
    if (form.catalogServiceId && activeDays.length > 0) {
      return !activeDays.includes(d.getDay());
    }
    return false;
  };

  const handleSubmit = async () => {
    setTouched(true);
    setFormError(null);

    if (!form.catalogServiceId) return setFormError("Completá los campos obligatorios.");
    if (hasEmployees && !assignedTo) return setFormError("Completá los campos obligatorios.");
    if (!form.clientName.trim()) return setFormError("Completá los campos obligatorios.");
    if (!form.clientEmail && !form.clientPhone) return setFormError("Completá los campos obligatorios.");
    if (availableSlots.length === 0) return setFormError("No hay horarios disponibles para este día.");

    const payload: AppointmentCreatePayload = {
      ...form,
      startTime: form.startTime.length === 5 ? form.startTime + ":00" : form.startTime,
      employeeId: hasEmployees ? form.employeeId : undefined,
      clientEmail: form.clientEmail || undefined,
      clientPhone: form.clientPhone || undefined,
      internalNote: form.internalNote || undefined,
    };

    setSaving(true);
    try {
      const created = await appointmentsApi.create(payload);
      if (created.date === date) {
        setAppointments((prev) => [...prev, created].sort((a, b) => a.startTime.localeCompare(b.startTime)));
      }
      setShowForm(false);
      setAssignedTo("");
      setTouched(false);
      setForm({ catalogServiceId: 0, employeeId: undefined, date, startTime: "09:00:00", clientName: "", clientEmail: "", clientPhone: "", internalNote: "" });
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : "Error al crear el turno.";
      setFormError(msg);
    } finally {
      setSaving(false);
    }
  };

  const sorted = [...appointments].sort((a, b) => a.startTime.localeCompare(b.startTime));

  return (
    <div className="container-fluid p-0">
      <div className="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
        <div>
          <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">Agenda</h1>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            {sorted.length} turno{sorted.length !== 1 ? "s" : ""} para esta fecha
          </p>
        </div>
        <div className="d-flex gap-2 align-items-center">
          <input type="date" className="form-control" style={{ maxWidth: 200 }} value={date}
            onChange={(e) => setDate(e.target.value)} />
          <button className="btn-teal" style={{ whiteSpace: "nowrap" }}
            onClick={() => { setShowForm(true); setForm((f) => ({ ...f, date })); }}>
            + Nuevo turno
          </button>
        </div>
      </div>

      {error && <Alert variant="danger">{error}</Alert>}

      {showForm && (
        <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,.4)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center", overflowY: "auto", padding: "20px 0" }}>
          <div className="card-soft p-4" style={{ width: "100%", maxWidth: 480, background: "#fff", borderRadius: 16, margin: "auto" }}>
            <div className="d-flex justify-content-between align-items-center mb-3">
              <h5 className="mb-0 fw-bold" style={{ color: "var(--navy-900)" }}>Nuevo turno manual</h5>
              <button onClick={() => { setShowForm(false); setTouched(false); }} style={{ background: "none", border: "none", fontSize: 20, cursor: "pointer", color: "var(--gray-400)" }}>×</button>
            </div>

            {formError && <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>{formError}</Alert>}

            {/* Service */}
            <div className="mb-3">
              <label className="form-label fw-medium" style={{ fontSize: 12 }}>Servicio *</label>
              <select className={`form-select ${touched && !form.catalogServiceId ? "is-invalid" : ""}`}
                value={form.catalogServiceId}
                onChange={(e) => handleFormChange("catalogServiceId", Number(e.target.value))}>
                {services.length === 0 ? (
                  <option value={0} disabled>No tenés servicios activos creados</option>
                ) : (
                  <>
                    <option value={0}>Seleccioná un servicio</option>
                    {services.map((s) => (
                      <option key={s.id} value={s.id}>{s.name} ({s.durationMinutes} min)</option>
                    ))}
                  </>
                )}
              </select>
            </div>

            {/* Employee */}
            {hasEmployees && (
              <div className="mb-3">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Asignar a *</label>
                <select className={`form-select ${touched && !assignedTo ? "is-invalid" : ""}`}
                  value={assignedTo}
                  onChange={(e) => {
                    const val = e.target.value;
                    setAssignedTo(val);
                    if (val === "prestador") {
                      handleFormChange("employeeId", undefined);
                    } else if (val !== "") {
                      handleFormChange("employeeId", Number(val));
                    } else {
                      handleFormChange("employeeId", undefined);
                    }
                  }}>
                  <option value="">Seleccioná a un empleado</option>
                  <option value="prestador">{user?.nombre}</option>
                  {employees.map((e) => (
                    <option key={e.id} value={String(e.id)}>{e.name}</option>
                  ))}
                </select>
              </div>
            )}

            {/* Date and slot */}
            <div className="row g-2 mb-3">
              <div className="col-6">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Fecha *</label>
                <DatePicker
                  selected={form.date ? new Date(form.date + "T00:00:00") : null}
                  onChange={(d: Date | null) => {
                    if (d) handleFormChange("date", toDateString(d));
                  }}
                  filterDate={(d) => !isDateDisabled(d)}
                  minDate={TODAY}
                  dateFormat="dd/MM/yyyy"
                  className={`form-control ${touched && !form.date ? "is-invalid" : ""}`}
                  placeholderText="Seleccioná una fecha"
                  disabled={!form.catalogServiceId}
                />
                {!form.catalogServiceId && (
                  <div style={{ fontSize: 11, color: "var(--gray-400)", marginTop: 2 }}>
                    Primero seleccioná un servicio
                  </div>
                )}
              </div>
              <div className="col-6">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Horario *</label>
                {loadingSlots ? (
                  <div className="form-control text-muted" style={{ fontSize: 13 }}>Cargando slots...</div>
                ) : availableSlots.length > 0 ? (
                  <SlotPicker
                    slots={availableSlots}
                    value={form.startTime.slice(0, 5)}
                    onChange={(s) => handleFormChange("startTime", s + ":00")}
                  />
                ) : form.catalogServiceId ? (
                  <div className={`form-control ${touched ? "is-invalid" : "text-danger"}`} style={{ fontSize: 12 }}>
                    Sin horarios disponibles
                  </div>
                ) : (
                  <input type="time" className="form-control" value={form.startTime.slice(0, 5)}
                    onChange={(e) => handleFormChange("startTime", e.target.value + ":00")} disabled />
                )}
              </div>
            </div>

            {/* Client */}
            <div className="mb-3">
              <label className="form-label fw-medium" style={{ fontSize: 12 }}>Nombre del cliente *</label>
              <input type="text"
                className={`form-control ${touched && !form.clientName.trim() ? "is-invalid" : ""}`}
                placeholder="Ej: Juan Pérez" value={form.clientName}
                onChange={(e) => handleFormChange("clientName", e.target.value)} />
            </div>

            <div className="row g-2 mb-3">
              <div className="col-6">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Email *</label>
                <input type="email"
                  className={`form-control ${touched && !form.clientEmail && !form.clientPhone ? "is-invalid" : ""}`}
                  placeholder="cliente@mail.com" value={form.clientEmail}
                  onChange={(e) => handleFormChange("clientEmail", e.target.value)} />
              </div>
              <div className="col-6">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Teléfono *</label>
                <input type="tel"
                  className={`form-control ${touched && !form.clientEmail && !form.clientPhone ? "is-invalid" : ""}`}
                  placeholder="11 1234-5678" value={form.clientPhone}
                  onChange={(e) => handleFormChange("clientPhone", e.target.value)} />
              </div>
            </div>

            <div className="mb-4">
              <label className="form-label fw-medium" style={{ fontSize: 12 }}>Nota interna (opcional)</label>
              <textarea className="form-control" rows={2} placeholder="Ej: cliente sin teléfono, pago en efectivo..."
                value={form.internalNote} onChange={(e) => handleFormChange("internalNote", e.target.value)} />
            </div>

            <div className="d-flex justify-content-end gap-2">
              <button className="btn btn-outline-secondary" onClick={() => { setShowForm(false); setAssignedTo(""); setTouched(false); }} disabled={saving}>Cancelar</button>
              <button className="btn-teal" onClick={handleSubmit} disabled={saving}>
                {saving ? "Guardando..." : "Guardar turno"}
              </button>
            </div>
          </div>
        </div>
      )}

      {loading ? (
        <div className="text-center p-4" style={{ color: "var(--gray-400)" }}>Cargando turnos...</div>
      ) : sorted.length === 0 ? (
        <div className="card-soft p-5 text-center">
          <span style={{ fontSize: 40, display: "block", marginBottom: 12 }}>📅</span>
          <h5 className="fw-bold mb-2" style={{ color: "var(--navy-900)" }}>Sin turnos para esta fecha</h5>
          <p style={{ color: "var(--gray-600)", maxWidth: 380, margin: "0 auto" }}>
            Hacé clic en <b>+ Nuevo turno</b> para registrar un cliente presencial.
          </p>
        </div>
      ) : (
        <div className="row g-3">
          {sorted.map((a) => (
            <div className="col-12 col-md-6 col-xl-4" key={a.id}>
              <div className="card-soft p-3">
                <div className="d-flex justify-content-between align-items-start mb-2">
                  <div style={{ color: "var(--teal-600)", fontWeight: 600, fontSize: 15 }}>
                    {a.startTime.slice(0, 5)} – {a.endTime.slice(0, 5)}
                  </div>
                  {a.createdManually && <span className="chip chip-muted" style={{ fontSize: 11 }}>Manual</span>}
                </div>
                <div className="fw-medium" style={{ color: "var(--navy-900)" }}>{a.clientName}</div>
                <div style={{ fontSize: 13, color: "var(--gray-600)" }}>{a.serviceName}</div>
                {a.employeeName && (
                  <div style={{ fontSize: 12, color: "var(--teal-600)", marginTop: 2 }}>👤 {a.employeeName}</div>
                )}
                {(a.clientEmail || a.clientPhone) && (
                  <div style={{ fontSize: 12, color: "var(--gray-400)", marginTop: 4 }}>
                    {a.clientEmail && <span>{a.clientEmail}</span>}
                    {a.clientEmail && a.clientPhone && " · "}
                    {a.clientPhone && <span>{a.clientPhone}</span>}
                  </div>
                )}
                {a.internalNote && (
                  <div style={{ fontSize: 12, color: "var(--gray-600)", marginTop: 6, background: "var(--gray-50)", borderRadius: 6, padding: "4px 8px", borderLeft: "3px solid var(--teal-400)" }}>
                    📝 {a.internalNote}
                  </div>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
