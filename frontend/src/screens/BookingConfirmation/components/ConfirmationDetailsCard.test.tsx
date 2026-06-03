import { render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import type { PublicBookingDraft, PublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

import ConfirmationDetailsCard from "./ConfirmationDetailsCard";

vi.mock("@/screens/PublicHome/publicBookingStorage", () => ({
  readPublicBookingDraft: vi.fn(),
  readPublicBookingProvider: vi.fn(),
}));

vi.mock("@/utils/receiptPdf", () => ({
  downloadReceiptPdf: vi.fn(),
}));

import { readPublicBookingDraft, readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

const mockDraft = readPublicBookingDraft as ReturnType<typeof vi.fn>;
const mockProvider = readPublicBookingProvider as ReturnType<typeof vi.fn>;

const baseProvider: PublicBookingProvider = {
  slug: "test",
  name: "Test Provider",
  rubro: "x",
  activeServicesCount: 1,
  services: [
    { id: 10, name: "Corte", durationMinutes: 30, price: "1500", depositRequired: false },
  ],
};

const baseDraft: PublicBookingDraft = {
  serviceId: 10,
  serviceName: "Corte",
  date: "2030-06-10",
  dateLabel: "10 de junio",
  time: "14:00",
  clientName: "Ana Gómez",
  paymentReceiptId: "TRF-ABC",
  paymentReceiptStatus: "APPROVED",
  paymentReceiptCreatedAt: "2030-06-09T10:00:00",
};

beforeEach(() => {
  mockProvider.mockReturnValue(baseProvider);
});

afterEach(() => {
  vi.clearAllMocks();
});

describe("ConfirmationDetailsCard — banner pendiente vs botón comprobante", () => {
  it("para TRANSFER muestra el banner 'Turno en espera de confirmación' y NO el botón Descargar", () => {
    mockDraft.mockReturnValue({ ...baseDraft, paymentReceiptMethod: "TRANSFER" });

    render(<ConfirmationDetailsCard />);

    expect(screen.getByText("Turno en espera de confirmación")).toBeInTheDocument();
    expect(screen.getByText(/El comprobante estará disponible en/)).toBeInTheDocument();
    expect(screen.getByText("Mis turnos")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /descargar comprobante/i })).not.toBeInTheDocument();
  });

  it("para TRANSFER el estado del comprobante es 'Pendiente de confirmación'", () => {
    mockDraft.mockReturnValue({ ...baseDraft, paymentReceiptMethod: "TRANSFER" });

    render(<ConfirmationDetailsCard />);

    expect(screen.getByText("Pendiente de confirmación")).toBeInTheDocument();
    expect(screen.getByText("Transferencia bancaria")).toBeInTheDocument();
  });

  it("para CARD muestra el botón Descargar y NO el banner", () => {
    mockDraft.mockReturnValue({
      ...baseDraft,
      paymentReceiptMethod: "CARD",
      paymentCardLast4: "4242",
    });

    render(<ConfirmationDetailsCard />);

    expect(screen.getByRole("button", { name: /descargar comprobante/i })).toBeInTheDocument();
    expect(screen.queryByText("Turno en espera de confirmación")).not.toBeInTheDocument();
  });

  it("para MERCADO_PAGO muestra el botón Descargar y NO el banner", () => {
    mockDraft.mockReturnValue({ ...baseDraft, paymentReceiptMethod: "MERCADO_PAGO" });

    render(<ConfirmationDetailsCard />);

    expect(screen.getByRole("button", { name: /descargar comprobante/i })).toBeInTheDocument();
    expect(screen.queryByText(/espera de confirmación/i)).not.toBeInTheDocument();
  });

  it("para CASH muestra el botón Descargar y la sección 'Se abona el total ... en el local'", () => {
    mockDraft.mockReturnValue({ ...baseDraft, paymentReceiptMethod: "CASH" });

    render(<ConfirmationDetailsCard />);

    expect(screen.getByRole("button", { name: /descargar comprobante/i })).toBeInTheDocument();
    expect(screen.getByText(/Se abona el total/)).toBeInTheDocument();
    expect(screen.queryByText("Turno en espera de confirmación")).not.toBeInTheDocument();
  });

  it("para TRANSFER incluye en la sección de comprobante la etiqueta 'Transferencia bancaria'", () => {
    mockDraft.mockReturnValue({ ...baseDraft, paymentReceiptMethod: "TRANSFER" });

    render(<ConfirmationDetailsCard />);

    expect(screen.getByText("Transferencia bancaria")).toBeInTheDocument();
  });
});
