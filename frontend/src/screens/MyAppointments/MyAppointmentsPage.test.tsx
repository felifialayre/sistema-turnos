import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import type { Appointment } from "@/services/appointmentsApi";

import MyAppointmentsPage from "./MyAppointmentsPage";

vi.mock("@/utils/receiptPdf", () => ({
  downloadReceiptPdf: vi.fn(),
}));

vi.mock("@/models/auth/AuthContext", () => ({
  useClientAuth: () => ({ user: { username: "ana@mail.com", nombre: "Ana Gómez", rubro: "x", role: "USER" } }),
}));

const mockHook = vi.fn();
vi.mock("./hooks/useMyAppointments", () => ({
  useMyAppointments: () => mockHook(),
}));

import { downloadReceiptPdf } from "@/utils/receiptPdf";

const mockDownload = downloadReceiptPdf as ReturnType<typeof vi.fn>;

const baseAppointment: Appointment = {
  id: 1,
  catalogServiceId: 10,
  serviceName: "Corte de pelo",
  employeeId: null,
  employeeName: "Carlos",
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
  paymentStatus: "FULL_PAID",
  amountPaid: "1500",
  amountRemaining: "0",
  paymentMethod: "CARD",
  refundAmount: null,
  previewRefundAmount: null,
  cancellationWindowHours: null,
};

const renderPage = () =>
  render(
    <MemoryRouter>
      <MyAppointmentsPage />
    </MemoryRouter>,
  );

const mockUpcoming = (appointments: Appointment[]) => {
  mockHook.mockReturnValue({
    upcoming: appointments,
    past: [],
    loading: false,
    error: null,
    refetch: vi.fn(),
    page: 0,
    setPage: vi.fn(),
    totalPages: 1,
    totalElements: appointments.length,
  });
};

beforeEach(() => {
  mockHook.mockReset();
  mockDownload.mockReset();
});

afterEach(() => {
  vi.clearAllMocks();
});

describe("MyAppointmentsPage — botón 'Descargar comprobante'", () => {
  it("muestra el botón cuando paymentStatus = FULL_PAID y no está cancelado", () => {
    mockUpcoming([baseAppointment]);

    renderPage();

    expect(screen.getByRole("button", { name: /descargar comprobante/i })).toBeInTheDocument();
  });

  it("muestra el botón cuando paymentStatus = DEPOSIT_PAID y no está cancelado", () => {
    mockUpcoming([{ ...baseAppointment, paymentStatus: "DEPOSIT_PAID", amountPaid: "500", amountRemaining: "1000" }]);

    renderPage();

    expect(screen.getByRole("button", { name: /descargar comprobante/i })).toBeInTheDocument();
  });

  it("NO muestra el botón cuando paymentMethod = TRANSFER y paymentStatus = PENDING", () => {
    mockUpcoming([{ ...baseAppointment, paymentMethod: "TRANSFER", paymentStatus: "PENDING" }]);

    renderPage();

    expect(screen.queryByRole("button", { name: /descargar comprobante/i })).not.toBeInTheDocument();
    expect(screen.getByText("Pendiente confirmación")).toBeInTheDocument();
  });

  it("NO muestra el botón cuando el turno está cancelado, aunque el pago haya sido FULL_PAID", () => {
    mockHook.mockReturnValue({
      upcoming: [],
      past: [{ ...baseAppointment, cancelled: true, cancellationReason: "El cliente canceló" }],
      loading: false,
      error: null,
      refetch: vi.fn(),
      page: 0,
      setPage: vi.fn(),
      totalPages: 1,
      totalElements: 1,
    });

    renderPage();
    fireEvent.click(screen.getByRole("button", { name: /historial/i }));

    expect(screen.queryByRole("button", { name: /descargar comprobante/i })).not.toBeInTheDocument();
    expect(screen.getByText(/Cancelado: El cliente canceló/)).toBeInTheDocument();
  });

  it("NO muestra el botón cuando paymentStatus = NONE", () => {
    mockUpcoming([{ ...baseAppointment, paymentStatus: "NONE", amountPaid: "0" }]);

    renderPage();

    expect(screen.queryByRole("button", { name: /descargar comprobante/i })).not.toBeInTheDocument();
  });

  it("al click en el botón invoca downloadReceiptPdf con los datos del turno y método CARD", () => {
    mockUpcoming([baseAppointment]);

    renderPage();
    fireEvent.click(screen.getByRole("button", { name: /descargar comprobante/i }));

    expect(mockDownload).toHaveBeenCalledTimes(1);
    const arg = mockDownload.mock.calls[0][0];
    expect(arg.serviceLabel).toBe("Corte de pelo");
    expect(arg.employeeLabel).toBe("Carlos");
    expect(arg.clientName).toBe("Ana Gómez");
    expect(arg.receiptId).toBe("APT-1");
    expect(arg.receiptMethodLabel).toBe("Tarjeta");
    expect(arg.amountPaid).toBe(1500);
    expect(arg.totalAmount).toBe(1500);
    expect(arg.payingDeposit).toBe(false);
    expect(arg.isCash).toBe(false);
    expect(arg.fileNameDate).toBe("2030-06-10");
  });

  it("para un DEPOSIT_PAID calcula totalAmount = paid + remaining y payingDeposit=true", () => {
    mockUpcoming([{ ...baseAppointment, paymentStatus: "DEPOSIT_PAID", amountPaid: "500", amountRemaining: "1000" }]);

    renderPage();
    fireEvent.click(screen.getByRole("button", { name: /descargar comprobante/i }));

    const arg = mockDownload.mock.calls[0][0];
    expect(arg.amountPaid).toBe(500);
    expect(arg.totalAmount).toBe(1500);
    expect(arg.payingDeposit).toBe(true);
  });

  it("para CASH pasa isCash=true y traduce el método como 'Efectivo'", () => {
    mockUpcoming([{ ...baseAppointment, paymentMethod: "CASH", paymentStatus: "FULL_PAID" }]);

    renderPage();
    fireEvent.click(screen.getByRole("button", { name: /descargar comprobante/i }));

    const arg = mockDownload.mock.calls[0][0];
    expect(arg.isCash).toBe(true);
    expect(arg.receiptMethodLabel).toBe("Efectivo");
  });

  it("traduce TRANSFER, MERCADO_PAGO, CARD y CASH a su etiqueta en español", () => {
    const cases: Array<{ method: Appointment["paymentMethod"]; label: string }> = [
      { method: "TRANSFER", label: "Transferencia bancaria" },
      { method: "MERCADO_PAGO", label: "Mercado Pago" },
      { method: "CARD", label: "Tarjeta" },
      { method: "CASH", label: "Efectivo" },
    ];

    cases.forEach(({ method, label }) => {
      mockUpcoming([{ ...baseAppointment, paymentMethod: method, paymentStatus: "FULL_PAID" }]);
      const { unmount } = renderPage();
      fireEvent.click(screen.getByRole("button", { name: /descargar comprobante/i }));
      expect(mockDownload.mock.calls.at(-1)?.[0].receiptMethodLabel).toBe(label);
      unmount();
      mockDownload.mockClear();
    });
  });
});
