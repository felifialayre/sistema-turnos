import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import type { Appointment } from "@/services/appointmentsApi";

import { AppointmentDetailModal } from "./AppointmentDetailModal";

const baseAppointment: Appointment = {
  id: 1,
  catalogServiceId: 10,
  serviceName: "Corte de pelo",
  employeeId: null,
  employeeName: null,
  date: "2030-06-10",
  startTime: "14:00:00",
  endTime: "14:30:00",
  clientName: "Ana",
  clientLastName: "Gómez",
  clientEmail: "ana@mail.com",
  clientPhone: null,
  internalNote: null,
  createdManually: false,
  cancelled: false,
  cancellationReason: null,
  cancelledAt: null,
  depositRequired: false,
  depositAmount: null,
  depositRefundable: null,
  paymentStatus: "NONE",
  amountPaid: null,
  amountRemaining: null,
  paymentMethod: null,
  refundAmount: null,
  previewRefundAmount: null,
  cancellationWindowHours: null,
};

const baseProps = {
  providerName: "Prestadora",
  cancelConfirm: false,
  cancelling: false,
  setCancelConfirm: vi.fn(),
  onClose: vi.fn(),
  onCancel: vi.fn(),
};

describe("AppointmentDetailModal — estado de pago", () => {
  it("muestra 'Pagado' con el monto pagado y SIN 'Resta' cuando paymentStatus = FULL_PAID", () => {
    render(
      <AppointmentDetailModal
        {...baseProps}
        appointment={{
          ...baseAppointment,
          paymentStatus: "FULL_PAID",
          amountPaid: "1500",
          amountRemaining: "0",
        }}
      />,
    );

    expect(screen.getByText("Pagado")).toBeInTheDocument();
    expect(screen.getByText(/\$1\.500,00/)).toBeInTheDocument();
    expect(screen.queryByText(/Resta:/)).not.toBeInTheDocument();
  });

  it("muestra 'Con seña' con monto pagado y monto restante cuando paymentStatus = DEPOSIT_PAID", () => {
    render(
      <AppointmentDetailModal
        {...baseProps}
        appointment={{
          ...baseAppointment,
          paymentStatus: "DEPOSIT_PAID",
          amountPaid: "500",
          amountRemaining: "1000",
        }}
      />,
    );

    expect(screen.getByText("Con seña")).toBeInTheDocument();
    expect(screen.getByText(/\$500,00/)).toBeInTheDocument();
    expect(screen.getByText(/Resta:/)).toBeInTheDocument();
    expect(screen.getByText(/\$1\.000,00/)).toBeInTheDocument();
  });

  it("muestra 'Pago pendiente' cuando paymentStatus = PENDING", () => {
    render(
      <AppointmentDetailModal
        {...baseProps}
        appointment={{
          ...baseAppointment,
          paymentStatus: "PENDING",
          amountPaid: "0",
          amountRemaining: "1500",
        }}
      />,
    );

    expect(screen.getByText("Pago pendiente")).toBeInTheDocument();
    expect(screen.getByText(/Resta:/)).toBeInTheDocument();
  });

  it("muestra 'Pago pendiente' cuando paymentStatus = NONE", () => {
    render(<AppointmentDetailModal {...baseProps} appointment={baseAppointment} />);

    expect(screen.getByText("Pago pendiente")).toBeInTheDocument();
  });

  it("muestra el método de pago traducido al español cuando está presente", () => {
    render(
      <AppointmentDetailModal
        {...baseProps}
        appointment={{ ...baseAppointment, paymentMethod: "TRANSFER", paymentStatus: "FULL_PAID", amountPaid: "1500" }}
      />,
    );

    expect(screen.getByText(/Vía:/)).toBeInTheDocument();
    expect(screen.getByText(/Transferencia bancaria/)).toBeInTheDocument();
  });

  it("traduce los 4 paymentMethod conocidos a su etiqueta en español", () => {
    const cases: Array<{ method: string; label: string }> = [
      { method: "MERCADO_PAGO", label: "Mercado Pago" },
      { method: "CARD", label: "Tarjeta de prueba" },
      { method: "TRANSFER", label: "Transferencia bancaria" },
      { method: "CASH", label: "Efectivo" },
    ];

    cases.forEach(({ method, label }) => {
      const { unmount } = render(
        <AppointmentDetailModal
          {...baseProps}
          appointment={{
            ...baseAppointment,
            paymentMethod: method,
            paymentStatus: "FULL_PAID",
            amountPaid: "100",
          }}
        />,
      );
      expect(screen.getByText(new RegExp(label))).toBeInTheDocument();
      unmount();
    });
  });

  it("no muestra la fila 'Vía:' si paymentMethod es null o desconocido", () => {
    render(
      <AppointmentDetailModal
        {...baseProps}
        appointment={{ ...baseAppointment, paymentMethod: "ALGO_RARO", paymentStatus: "FULL_PAID", amountPaid: "100" }}
      />,
    );

    expect(screen.queryByText(/Vía:/)).not.toBeInTheDocument();
  });

  it("muestra la sección 'Seña Requerida' con monto y etiqueta reembolsable/no reembolsable", () => {
    render(
      <AppointmentDetailModal
        {...baseProps}
        appointment={{
          ...baseAppointment,
          depositRequired: true,
          depositAmount: "500",
          depositRefundable: true,
        }}
      />,
    );

    expect(screen.getByText(/Seña Requerida:/)).toBeInTheDocument();
    expect(screen.getByText(/\$500,00/)).toBeInTheDocument();
    expect(screen.getByText(/reembolsable/)).toBeInTheDocument();
  });

  it("reconoce los aliases legacy PAID y DEPOSIT", () => {
    const { rerender } = render(
      <AppointmentDetailModal
        {...baseProps}
        appointment={{
          ...baseAppointment,
          paymentStatus: "PAID" as Appointment["paymentStatus"],
          amountPaid: "100",
        }}
      />,
    );
    expect(screen.getByText("Pagado")).toBeInTheDocument();

    rerender(
      <AppointmentDetailModal
        {...baseProps}
        appointment={{
          ...baseAppointment,
          paymentStatus: "DEPOSIT" as Appointment["paymentStatus"],
          amountPaid: "100",
        }}
      />,
    );
    expect(screen.getByText("Con seña")).toBeInTheDocument();
  });

  it("formatea como $0,00 cuando amountPaid es null", () => {
    render(<AppointmentDetailModal {...baseProps} appointment={baseAppointment} />);

    expect(screen.getAllByText(/\$0,00/).length).toBeGreaterThan(0);
  });
});
