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

  const formatCurrency = (value: string | number | null | undefined) => {
    if (value == null) return "$0,00";
    const num = typeof value === "string" ? parseFloat(value) : value;
    return isNaN(num)
      ? "$0,00"
      : `$${num.toLocaleString("es-AR", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  };

  const getPaymentBadgeConfig = (status: string | undefined) => {
    switch (status) {
      case "FULL_PAID":
      case "PAID":
        return { label: "Pagado", color: "#0f5132", bg: "#d1e7dd" };
      case "DEPOSIT_PAID":
      case "DEPOSIT":
        return { label: "Con seña", color: "#664d03", bg: "#fff3cd" };
      case "PENDING":
      case "NONE":
      case "STRIPE_PENDING":
      default:
        return { label: "Pago pendiente", color: "#842029", bg: "#f8d7da" };
    }
  };

  const legacyAppointment = appointment as Partial<{ status: string; paid: number; remaining: number }>;
  const currentStatus = (appointment.paymentStatus ?? legacyAppointment.status ?? "NONE") as string;
  const currentPaid = appointment.amountPaid ?? legacyAppointment.paid ?? 0;
  const currentRemaining = appointment.amountRemaining ?? legacyAppointment.remaining ?? 0;

  const getPaymentMethodLabel = (method: string | null | undefined) => {
    switch (method) {
      case "MERCADO_PAGO":
        return "Mercado Pago";
      case "CARD":
        return "Tarjeta de prueba";
      case "TRANSFER":
        return "Transferencia bancaria";
      case "CASH":
        return "Efectivo";
      default:
        return null;
    }
  };

  const badge = getPaymentBadgeConfig(currentStatus);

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
            {appointment.clientName}
            {appointment.clientLastName ? ` ${appointment.clientLastName}` : ""}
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
          <div>
            🛎️ <b>Servicio:</b> {appointment.serviceName}
          </div>
          <div>
            🕐 <b>Horario:</b> {appointment.startTime.slice(0, 5)} – {appointment.endTime.slice(0, 5)} hs
          </div>
          <div>
            👤 <b>Empleado:</b> {appointment.employeeName ?? providerName}
          </div>
          {appointment.clientEmail && (
            <div>
              📧 <b>Email:</b> {appointment.clientEmail}
            </div>
          )}
          {appointment.clientPhone && (
            <div>
              📱 <b>Teléfono:</b> {appointment.clientPhone}
            </div>
          )}

          {appointment.internalNote && (
            <div className="mt-1 p-2 bg-light rounded" style={{ fontSize: 12, borderLeft: "3px solid #dee2e6" }}>
              📝 <b>Nota interna:</b> {appointment.internalNote.replace(/^Reserva web - /i, "")}
            </div>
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
              💳 <b>Seña Requerida:</b> {formatCurrency(appointment.depositAmount)}{" "}
              <span style={{ color: "var(--gray-500)", fontSize: 11 }}>
                ({appointment.depositRefundable ? "reembolsable" : "no reembolsable"})
              </span>
            </div>
          )}

          <div style={{ background: badge.bg, color: badge.color, borderRadius: 8, padding: "8px 12px", marginTop: 4 }}>
            <div className="fw-bold">
              <b>Estado de pago:</b> {badge.label}
            </div>

            <div style={{ fontSize: 12, marginTop: 4, borderTop: `1px solid ${badge.color}22`, paddingTop: 4 }}>
              <span>
                <b>Pagado:</b> {formatCurrency(currentPaid)}
              </span>
              {currentStatus !== "FULL_PAID" && currentStatus !== "PAID" && (
                <span className="ms-3">
                  · <b>Resta:</b> {formatCurrency(currentRemaining)}
                </span>
              )}
              {getPaymentMethodLabel(appointment.paymentMethod) && (
                <span className="ms-3">
                  · <b>Vía:</b> {getPaymentMethodLabel(appointment.paymentMethod)}
                </span>
              )}
            </div>
          </div>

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
                ¿Confirmás la cancelación del turno de <b>{appointment.clientName}</b>?
              </p>

              <div style={{ marginBottom: "12px", display: "flex", alignItems: "center", gap: "8px" }}>
                <input
                  type="checkbox"
                  id="notifyClient"
                  checked={notifyClient}
                  onChange={(e) => setNotifyClient(e.target.checked)}
                />
                <label
                  htmlFor="notifyClient"
                  style={{ fontSize: 13, color: "var(--gray-700)", margin: 0, cursor: "pointer" }}
                >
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
