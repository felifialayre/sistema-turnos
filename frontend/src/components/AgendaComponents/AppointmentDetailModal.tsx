import { useState } from "react";
import type { Appointment } from "@/services/appointmentsApi";

interface Props {
  appointment: Appointment | null;
  providerName: string;
  cancelConfirm: boolean;
  cancelling: boolean;
  setCancelConfirm: (v: boolean) => void;
  onClose: () => void;
  onCancel: (notifyClient: boolean) => void; 
}

export function AppointmentDetailModal({
  appointment,
  providerName,
  cancelConfirm,
  cancelling,
  setCancelConfirm,
  onClose,
  onCancel,
}: Props) {

  const [notifyClient, setNotifyClient] = useState(true);

  if (!appointment) return null;
  const appointmentDate = new Date(appointment.date + "T" + appointment.startTime);
  const isPast = appointmentDate < new Date();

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
      }}
      onClick={onClose}
    >
      <div
        className="card-soft p-4"
        style={{ width: "100%", maxWidth: 380, background: "#fff", borderRadius: 16 }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="d-flex justify-content-between align-items-center mb-3">
          <h5 className="mb-0 fw-bold" style={{ color: "var(--navy-900)" }}>
            {appointment.clientName}{appointment.clientLastName ? ` ${appointment.clientLastName}` : ""}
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
        <div style={{ fontSize: 13, color: "var(--gray-600)" }} className="d-flex flex-column gap-2">
          <div>🛎️ <b>Servicio:</b> {appointment.serviceName}</div>
          <div>
            🕐 <b>Horario:</b> {appointment.startTime.slice(0, 5)} – {appointment.endTime.slice(0, 5)}
          </div>
          <div>
            👤 <b>Empleado:</b> {appointment.employeeName ?? providerName}
          </div>
          {appointment.clientEmail && <div>📧 <b>Email:</b> {appointment.clientEmail}</div>}
          {appointment.clientPhone && <div>📱 <b>Teléfono:</b> {appointment.clientPhone}</div>}
          {appointment.internalNote && (
            <div>💳 <b>Pago:</b> {appointment.internalNote.replace(/^Reserva web - /i, "")}</div>
          )}

          {appointment.depositRequired && appointment.depositAmount && (
            <div
              style={{
                background: "var(--teal-50, #f0fdfa)",
                border: "1px solid var(--teal-200, #99f6e4)",
                borderRadius: 8,
                padding: "8px 12px",
                marginTop: 4,
              }}
            >
              💳 <b>Seña:</b> $
              {Number(appointment.depositAmount).toLocaleString("es-AR", { minimumFractionDigits: 2 })}{" "}
              <span style={{ color: "var(--gray-500)" }}>
                ({appointment.depositRefundable ? "reembolsable" : "no reembolsable"})
              </span>
            </div>
          )}
          <div>
            <span className="chip chip-muted" style={{ fontSize: 11 }}>
              {appointment.createdManually ? "Turno manual" : "Turno digital"}
            </span>
          </div>
        </div>
        <div className="mt-3 pt-3" style={{ borderTop: "1px solid var(--gray-100)" }}>
          {cancelConfirm ? (
            <div>
              <p style={{ fontSize: 13, color: "var(--gray-600)", marginBottom: 8 }}>
                ¿Confirmás la cancelación del turno de <b>{appointment.clientName}{appointment.clientLastName ? ` ${appointment.clientLastName}` : ""}</b>?
              </p>
              
              {/* Notification Checkbox */}
              <div style={{ marginBottom: "12px", display: "flex", alignItems: "center", gap: "8px" }}>
                <input
                  type="checkbox"
                  id="notifyClient"
                  checked={notifyClient}
                  onChange={(e) => setNotifyClient(e.target.checked)}
                />
                <label htmlFor="notifyClient" style={{ fontSize: 13, color: "var(--gray-700)", margin: 0, cursor: "pointer" }}>
                  Notificar al cliente por Telegram
                </label>
              </div>

              <div className="d-flex gap-2">
                <button className="btn btn-danger btn-sm" onClick={() => onCancel(notifyClient)} disabled={cancelling}>
                  {cancelling ? "Cancelando..." : "Sí, cancelar"}
                </button>
                <button
                  className="btn btn-outline-secondary btn-sm"
                  onClick={() => setCancelConfirm(false)}
                  disabled={cancelling}
                >
                  Volver
                </button>
              </div>
            </div>
          ) : (
            <button
              className="btn btn-outline-danger btn-sm w-100"
              onClick={() => setCancelConfirm(true)}
              disabled={isPast}
              title={isPast ? "No se puede cancelar un turno pasado" : ""}
            >
              Cancelar turno
            </button>
          )}
        </div>
      </div>
    </div>
  );
}