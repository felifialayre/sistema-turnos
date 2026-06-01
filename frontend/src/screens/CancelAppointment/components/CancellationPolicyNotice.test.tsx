import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import type { Appointment } from "@/services/appointmentsApi";
import CancellationPolicyNotice from "./CancellationPolicyNotice";

function buildAppointment(overrides: Partial<Appointment> = {}): Appointment {
  return {
    id: 1,
    catalogServiceId: 10,
    serviceName: "Corte",
    employeeId: null,
    employeeName: null,
    date: "2026-06-10",
    startTime: "15:00",
    endTime: "16:00",
    clientName: "Ana",
    clientLastName: null,
    clientEmail: "ana@x.com",
    clientPhone: null,
    internalNote: null,
    createdManually: false,
    cancelled: false,
    cancellationReason: null,
    cancelledAt: null,
    depositRequired: true,
    depositAmount: "3000.00",
    depositRefundable: true,
    paymentStatus: "FULL_PAID",
    amountPaid: "10000.00",
    amountRemaining: "0.00",
    paymentMethod: "MERCADO_PAGO",
    refundAmount: null,
    previewRefundAmount: null,
    cancellationWindowHours: 24,
    ...overrides,
  };
}

describe("CancellationPolicyNotice", () => {
  it("si no pagó nada, no renderiza nada", () => {
    const appt = buildAppointment({ paymentStatus: "NONE", amountPaid: "0.00", previewRefundAmount: "0.00" });
    const { container } = render(<CancellationPolicyNotice appointment={appt} />);
    expect(container).toBeEmptyDOMElement();
  });

  it("FULL_PAID dentro de ventana (refund = total): muestra 'Reembolso completo'", () => {
    const appt = buildAppointment({
      paymentStatus: "FULL_PAID",
      amountPaid: "10000.00",
      previewRefundAmount: "10000.00",
    });
    render(<CancellationPolicyNotice appointment={appt} />);
    expect(screen.getByText("Reembolso completo")).toBeInTheDocument();
    expect(screen.getByText(/te reembolsamos/i)).toBeInTheDocument();
    expect(screen.getByText(/todo/i)).toBeInTheDocument();
  });

  it("FULL_PAID fuera de ventana (refund = total - seña): muestra 'Reembolso parcial' con detalle de seña retenida", () => {
    const appt = buildAppointment({
      paymentStatus: "FULL_PAID",
      amountPaid: "10000.00",
      previewRefundAmount: "7000.00",
    });
    render(<CancellationPolicyNotice appointment={appt} />);
    expect(screen.getByText("Reembolso parcial")).toBeInTheDocument();
    // El monto reembolsado y el retenido deben aparecer.
    expect(screen.getByText(/7\.000,00/)).toBeInTheDocument();
    expect(screen.getByText(/3\.000,00/)).toBeInTheDocument();
    expect(screen.getByText(/seña/i)).toBeInTheDocument();
  });

  it("DEPOSIT_PAID no refundable: muestra mensaje específico de seña no reembolsable", () => {
    const appt = buildAppointment({
      paymentStatus: "DEPOSIT_PAID",
      amountPaid: "3000.00",
      depositRefundable: false,
      previewRefundAmount: "0.00",
    });
    render(<CancellationPolicyNotice appointment={appt} />);
    expect(screen.getByText("Sin reembolso")).toBeInTheDocument();
    expect(screen.getByText(/no es reembolsable/i)).toBeInTheDocument();
  });

  it("FULL_PAID fuera de ventana sin seña configurada (refund = 0): muestra 'Sin reembolso'", () => {
    const appt = buildAppointment({
      paymentStatus: "FULL_PAID",
      amountPaid: "10000.00",
      depositRefundable: null,
      previewRefundAmount: "0.00",
    });
    render(<CancellationPolicyNotice appointment={appt} />);
    expect(screen.getByText("Sin reembolso")).toBeInTheDocument();
    expect(screen.getByText(/ya pasó el plazo/i)).toBeInTheDocument();
  });
});
