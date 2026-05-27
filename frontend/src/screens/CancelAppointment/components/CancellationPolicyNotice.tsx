import { type Appointment } from "@/services/appointmentsApi";

export default function CancellationPolicyNotice({ appointment }: { appointment: Appointment }) {
  const hasDeposit = appointment.depositRequired && appointment.depositAmount;
  const depositRefundable = appointment.depositRefundable;

  if (!hasDeposit) return null;

  return (
    <div style={{
      background: "var(--pt-danger-light)", borderRadius: "var(--pt-radius)", padding: 16,
      textAlign: "left", marginBottom: 24, borderLeft: "3px solid var(--pt-danger)",
    }}>
      <div style={{ fontSize: 13, fontWeight: 600, color: "var(--pt-danger)", marginBottom: 4 }}>
        Política de cancelación
      </div>
      <div style={{ fontSize: 13, color: "var(--pt-gray-600)" }}>
        {depositRefundable
          ? <>La seña de <strong>${Number(appointment.depositAmount).toLocaleString("es-AR", { minimumFractionDigits: 2 })} es reembolsable</strong>.</>
          : <>La seña de <strong>${Number(appointment.depositAmount).toLocaleString("es-AR", { minimumFractionDigits: 2 })} no es reembolsable</strong>.</>
        }
      </div>
    </div>
  );
}
