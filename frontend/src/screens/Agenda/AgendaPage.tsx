import { useEffect, useState } from "react";
import { Alert } from "react-bootstrap";
import { appointmentsApi, type Appointment, type AppointmentCreatePayload } from "@/services/appointmentsApi";
import { servicesApi } from "@/services/servicesApi";
import type { Service } from "@/services/types";

export default function AgendaPage() {
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [services, setServices] = useState<Service[]>([]);
  const [date, setDate] = useState<string>(() => new Date().toISOString().slice(0, 10));
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [showForm, setShowForm] = useState(false);

  // Form state
  const [form, setForm] = useState<AppointmentCreatePayload>({
    catalogServiceId: 0,
    date: new Date().toISOString().slice(0, 10),
    startTime: "09:00:00",
    clientName: "",
    clientEmail: "",
    clientPhone: "",
    internalNote: "",
  });
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    servicesApi.list()
      .then((res) => setServices(res.filter((s) => s.active)))
      .catch(() => setServices([]));
  }, []);

  useEffect(() => {
    setLoading(true);
    setError(null);
    appointmentsApi.getByDate(date)
      .then(setAppointments)
      .catch(() => setError("Error al cargar los turnos."))
      .finally(() => setLoading(false));
  }, [date]);

  const handleFormChange = (field: keyof AppointmentCreatePayload, value: string | number) => {
    setForm((prev) => ({ ...prev, [field]: value }));
  };

  const handleSubmit = async () => {
    setFormError(null);

    if (!form.catalogServiceId) return setFormError("Seleccioná un servicio.");
    if (!form.clientName.trim()) return setFormError("Ingresá el nombre del cliente.");
    if (!form.clientEmail && !form.clientPhone) return setFormError("Ingresá al menos un email o teléfono del cliente.");

    const payload: AppointmentCreatePayload = {
      ...form,
      startTime: form.startTime.length === 5 ? form.startTime + ":00" : form.startTime,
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
      setForm({
        catalogServiceId: 0,
        date,
        startTime: "09:00:00",
        clientName: "",
        clientEmail: "",
        clientPhone: "",
        internalNote: "",
      });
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
      {/* Header */}
      <div className="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
        <div>
          <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
            Agenda
          </h1>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            {sorted.length} turno{sorted.length !== 1 ? "s" : ""} para esta fecha
          </p>
        </div>
        <div className="d-flex gap-2 align-items-center">
          <input
            type="date"
            className="form-control"
            style={{ maxWidth: 200 }}
            value={date}
            onChange={(e) => setDate(e.target.value)}
          />
          <button className="btn-teal" onClick={() => { setShowForm(true); setForm((f) => ({ ...f, date })); }}>
            + Nuevo turno
          </button>
        </div>
      </div>

      {error && <Alert variant="danger">{error}</Alert>}

      {/* Modal form */}
      {showForm && (
        <div style={{
          position: "fixed", inset: 0, background: "rgba(0,0,0,.4)",
          zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center",
        }}>
          <div className="card-soft p-4" style={{ width: "100%", maxWidth: 480, background: "#fff", borderRadius: 16 }}>
            <div className="d-flex justify-content-between align-items-center mb-3">
              <h5 className="mb-0 fw-bold" style={{ color: "var(--navy-900)" }}>Nuevo turno manual</h5>
              <button onClick={() => setShowForm(false)} style={{ background: "none", border: "none", fontSize: 20, cursor: "pointer", color: "var(--gray-400)" }}>×</button>
            </div>

            {formError && <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>{formError}</Alert>}

            <div className="mb-3">
              <label className="form-label fw-medium" style={{ fontSize: 12 }}>Servicio</label>
              <select
                className="form-select"
                value={form.catalogServiceId}
                onChange={(e) => handleFormChange("catalogServiceId", Number(e.target.value))}
              >
                <option value={0}>Seleccioná un servicio</option>
                {services.map((s) => (
                  <option key={s.id} value={s.id}>{s.name} ({s.durationMinutes} min)</option>
                ))}
              </select>
            </div>

            <div className="row g-2 mb-3">
              <div className="col-6">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Fecha</label>
                <input
                  type="date"
                  className="form-control"
                  value={form.date}
                  onChange={(e) => handleFormChange("date", e.target.value)}
                />
              </div>
              <div className="col-6">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Horario</label>
                <input
                  type="time"
                  className="form-control"
                  value={form.startTime.slice(0, 5)}
                  onChange={(e) => handleFormChange("startTime", e.target.value + ":00")}
                />
              </div>
            </div>

            <div className="mb-3">
              <label className="form-label fw-medium" style={{ fontSize: 12 }}>Nombre del cliente *</label>
              <input
                type="text"
                className="form-control"
                placeholder="Ej: Juan Pérez"
                value={form.clientName}
                onChange={(e) => handleFormChange("clientName", e.target.value)}
              />
            </div>

            <div className="row g-2 mb-3">
              <div className="col-6">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Email</label>
                <input
                  type="email"
                  className="form-control"
                  placeholder="cliente@mail.com"
                  value={form.clientEmail}
                  onChange={(e) => handleFormChange("clientEmail", e.target.value)}
                />
              </div>
              <div className="col-6">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>Teléfono</label>
                <input
                  type="tel"
                  className="form-control"
                  placeholder="11 1234-5678"
                  value={form.clientPhone}
                  onChange={(e) => handleFormChange("clientPhone", e.target.value)}
                />
              </div>
            </div>

            <div className="mb-4">
              <label className="form-label fw-medium" style={{ fontSize: 12 }}>Nota interna (opcional)</label>
              <textarea
                className="form-control"
                rows={2}
                placeholder="Ej: cliente sin teléfono, pago en efectivo..."
                value={form.internalNote}
                onChange={(e) => handleFormChange("internalNote", e.target.value)}
              />
            </div>

            <div className="d-flex justify-content-end gap-2">
              <button
                className="btn btn-outline-secondary"
                onClick={() => setShowForm(false)}
                disabled={saving}
              >
                Cancelar
              </button>
              <button className="btn-teal" onClick={handleSubmit} disabled={saving}>
                {saving ? "Guardando..." : "Guardar turno"}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* List of appointments */}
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
                  <div
                    style={{
                      fontFamily: "var(--mono)",
                      color: "var(--teal-600)",
                      fontWeight: 600,
                      fontSize: 15,
                    }}
                  >
                    {a.startTime.slice(0, 5)} – {a.endTime.slice(0, 5)}
                  </div>
                  {a.createdManually && (
                    <span className="chip chip-muted" style={{ fontSize: 11 }}>Manual</span>
                  )}
                </div>
                <div className="fw-medium" style={{ color: "var(--navy-900)" }}>{a.clientName}</div>
                <div style={{ fontSize: 13, color: "var(--gray-600)" }}>{a.serviceName}</div>
                {(a.clientEmail || a.clientPhone) && (
                  <div style={{ fontSize: 12, color: "var(--gray-400)", marginTop: 4 }}>
                    {a.clientEmail && <span>{a.clientEmail}</span>}
                    {a.clientEmail && a.clientPhone && " · "}
                    {a.clientPhone && <span>{a.clientPhone}</span>}
                  </div>
                )}
                {a.internalNote && (
                  <div style={{
                    fontSize: 12, color: "var(--gray-600)", marginTop: 6,
                    background: "var(--gray-50)", borderRadius: 6, padding: "4px 8px",
                    borderLeft: "3px solid var(--teal-400)",
                  }}>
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
