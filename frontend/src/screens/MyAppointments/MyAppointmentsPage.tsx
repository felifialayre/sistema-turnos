import { useState } from "react";
import { Link } from "react-router-dom";

import Pagination from "@/components/Pagination/Pagination";
import PublicShell from "@/components/PublicLayout/PublicShell";
import { useClientAuth as useAuth } from "@/models/auth/AuthContext";
import { type Appointment } from "@/services/appointmentsApi";
import { downloadReceiptPdf } from "@/utils/receiptPdf";

import AppointmentsTabs, { type AppointmentsTab } from "./components/AppointmentsTabs";
import { useMyAppointments } from "./hooks/useMyAppointments";

const PAGE_SIZE = 5;
const CANCEL_MIN_HOURS = 2;

function formatDate(d: string): string {
  return new Intl.DateTimeFormat("es-AR", { weekday: "long", day: "numeric", month: "long" })
    .format(new Date(`${d}T00:00:00`));
}

function statusBadge(a: Appointment, isPast: boolean) {
  if (a.cancelled) return { label: "Cancelado", cls: "pt-badge-gray" };
  if (a.paymentMethod === "TRANSFER" && a.paymentStatus === "PENDING")
    return { label: "Pendiente confirmación", cls: "pt-badge-warning", style: { background: "#fff3cd", color: "#856404" } };
  if (isPast) return { label: "Pasado", cls: "pt-badge-gray" };
  return { label: "Próximo", cls: "pt-badge-teal" };
}

function AppointmentCard({ appointment }: { appointment: Appointment }) {
  const now = new Date();
  const startDateTime = new Date(`${appointment.date}T${appointment.startTime}`);
  const isPast = appointment.cancelled || startDateTime <= now;
  const hoursToStart = (startDateTime.getTime() - now.getTime()) / 36e5;
  const withinPolicyWindow = !isPast && hoursToStart < CANCEL_MIN_HOURS;
  const status = statusBadge(appointment, isPast);

  const isPending = appointment.paymentMethod === "TRANSFER" && appointment.paymentStatus === "PENDING";
  const canDownloadReceipt =
    !appointment.cancelled &&
    !isPending &&
    (appointment.paymentStatus === "FULL_PAID" || appointment.paymentStatus === "DEPOSIT_PAID");

  const handleDownload = () => {
    const total = Number(appointment.amountRemaining ?? 0) + Number(appointment.amountPaid ?? 0);
    const amountPaid = Number(appointment.amountPaid ?? 0);
    downloadReceiptPdf({
      providerLabel: "TurnosApp",
      serviceLabel: appointment.serviceName,
      employeeLabel: appointment.employeeName ?? "Cualquier disponible",
      dateTimeLabel: `${formatDate(appointment.date)} · ${appointment.startTime.slice(0, 5)}`,
      clientName: `${appointment.clientName ?? ""} ${appointment.clientLastName ?? ""}`.trim() || "Cliente",
      receiptId: `APT-${appointment.id}`,
      receiptStatusLabel: "Confirmado",
      receiptMethodLabel: appointment.paymentMethod === "TRANSFER" ? "Transferencia bancaria"
                         : appointment.paymentMethod === "MERCADO_PAGO" ? "Mercado Pago"
                         : appointment.paymentMethod === "CARD" ? "Tarjeta"
                         : appointment.paymentMethod === "CASH" ? "Efectivo" : "—",
      receiptAccentLabel: appointment.paymentMethod ?? "—",
      receiptAccentColor: "#0d6efd",
      paidAt: new Date().toLocaleString("es-AR"),
      amountPaid,
      totalAmount: total > 0 ? total : amountPaid,
      payingDeposit: appointment.paymentStatus === "DEPOSIT_PAID",
      isCash: appointment.paymentMethod === "CASH",
      fileNameDate: appointment.date,
    });
  };

  return (
    <div className="pt-card pt-appointment-card" style={{
      padding: "20px 24px", marginBottom: 12,
      borderLeft: isPast ? undefined : isPending ? "4px solid #ffc107" : "4px solid var(--pt-teal)",
      opacity: isPast ? 0.75 : 1, display: "flex", justifyContent: "space-between", alignItems: "flex-start",
    }}>
      <div>
        <div style={{ fontSize: 17, fontWeight: 700, marginBottom: 4 }}>{appointment.serviceName}</div>
        <div style={{ display: "flex", flexDirection: "column", gap: 4, marginBottom: 12 }}>
          <div style={{ fontSize: 14, color: "var(--pt-gray-600)" }}>
            📅 {formatDate(appointment.date)} · {appointment.startTime.slice(0, 5)} – {appointment.endTime.slice(0, 5)}
          </div>
          <div style={{ fontSize: 14, color: "var(--pt-gray-600)" }}>
            👤 {appointment.employeeName ?? "Cualquier disponible"}
          </div>
          {isPending && (
            <div style={{ fontSize: 13, color: "#856404", background: "#fff3cd", padding: "6px 10px", borderRadius: 6 }}>
              ⏳ Reservado con transferencia. A confirmar por el prestador.
            </div>
          )}
          {appointment.cancelled && appointment.cancellationReason && (
            <div style={{ fontSize: 13, color: "#dc3545" }}>Cancelado: {appointment.cancellationReason}</div>
          )}
        </div>
        <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
          {!appointment.cancelled && !isPast && !withinPolicyWindow && (
            <Link to={`/turno/cancelar/${appointment.id}`} className="pt-btn pt-btn-danger pt-btn-sm">Cancelar turno</Link>
          )}
          {!appointment.cancelled && !isPast && withinPolicyWindow && (
            <button className="pt-btn pt-btn-sm" disabled
              title={`Solo podés cancelar hasta ${CANCEL_MIN_HOURS} horas antes del turno.`}
              style={{ background: "var(--pt-gray-100)", color: "var(--pt-gray-500)", cursor: "not-allowed" }}>
              Cancelar turno
            </button>
          )}
          {canDownloadReceipt && (
            <button onClick={handleDownload} className="pt-btn pt-btn-sm pt-btn-ghost">📄 Descargar comprobante</button>
          )}
        </div>
      </div>
      <span className={`pt-badge ${status.cls}`} style={{ fontSize: 12, padding: "5px 12px", whiteSpace: "nowrap", ...(status.style || {}) }}>
        {status.label}
      </span>
    </div>
  );
}

export default function MyAppointmentsPage() {
  const { user } = useAuth();
  const [tab, setTab] = useState<AppointmentsTab>("upcoming");
  const [page, setPage] = useState(0);
  const { upcoming, past, loading, error } = useMyAppointments();

  const list: Appointment[] = tab === "upcoming" ? upcoming : past;
  const totalPages = Math.ceil(list.length / PAGE_SIZE);
  const paged = list.slice(page * PAGE_SIZE, page * PAGE_SIZE + PAGE_SIZE);

  const initials = user?.nombre
    ? user.nombre.split(" ").map((n: string) => n[0]).join("").slice(0, 2).toUpperCase()
    : (user?.username?.[0]?.toUpperCase() ?? "?");

  return (
    <PublicShell authenticated userInitials={initials}>
      <div className="pt-container">
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 28 }}>
          <div>
            <h1 style={{ fontSize: 28, fontWeight: 700, color: "var(--pt-navy)" }}>Mis turnos</h1>
            <div className="pt-text-muted">{user?.username}</div>
          </div>
          <Link to="/reservar" className="pt-btn pt-btn-primary pt-btn-lg">+ Reservar nuevo turno</Link>
        </div>

        <AppointmentsTabs active={tab} upcomingCount={upcoming.length} onChange={(t) => { setTab(t); setPage(0); }} />

        {loading && <p className="pt-text-muted">Cargando tus turnos...</p>}
        {error && <p style={{ color: "#dc3545" }}>{error}</p>}
        {!loading && !error && paged.map((a) => <AppointmentCard key={a.id} appointment={a} />)}
        {!loading && !error && list.length === 0 && (
          <div className="pt-card pt-text-center" style={{ color: "var(--pt-gray-500)" }}>
            {tab === "upcoming" ? "No tenés turnos próximos." : "No tenés turnos pasados."}
          </div>
        )}
        {!loading && !error && totalPages > 1 && (
          <Pagination page={page} totalPages={totalPages} totalElements={list.length} pageSize={PAGE_SIZE}
            onPageChange={(p) => { setPage(p); window.scrollTo({ top: 0, behavior: "smooth" }); }} />
        )}
      </div>
    </PublicShell>
  );
}
