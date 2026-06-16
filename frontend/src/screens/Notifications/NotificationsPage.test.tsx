import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import NotificationsPage from "./NotificationsPage";

vi.mock("@/services/notificationsApi", () => ({
  notificationsApi: {
    list: vi.fn(),
    markAllRead: vi.fn(),
  },
}));

vi.mock("@/services/appointmentsApi", () => ({
  appointmentsApi: {
    confirmTransfer: vi.fn(),
    rejectTransfer: vi.fn(),
  },
}));

import { appointmentsApi } from "@/services/appointmentsApi";
import { ApiError } from "@/services/apiClient";
import { notificationsApi } from "@/services/notificationsApi";

const mockList = notificationsApi.list as ReturnType<typeof vi.fn>;
const mockMarkAllRead = notificationsApi.markAllRead as ReturnType<typeof vi.fn>;
const mockConfirm = appointmentsApi.confirmTransfer as ReturnType<typeof vi.fn>;
const mockReject = appointmentsApi.rejectTransfer as ReturnType<typeof vi.fn>;

const transferPending = {
  id: "1",
  title: "Transferencia pendiente de verificación",
  body: "Ana Gómez reservó Corte el 10/06/2026 a las 14:30 y declaró el pago por TRANSFERENCIA por $1500.",
  date: "2026-06-01T09:00:00",
  read: false,
  type: "transfer_pending" as const,
  appointmentId: 77,
  actionRequired: true,
};

const transferResolved = {
  ...transferPending,
  id: "2",
  read: true,
  actionRequired: false,
};

const turnoNotif = {
  id: "3",
  title: "Turno cancelado por el cliente",
  body: "Juan canceló su turno.",
  date: "2026-06-01T08:00:00",
  read: false,
  type: "turno" as const,
};

const pageOf = (items: unknown[]) => ({
  content: items,
  page: 0,
  size: 10,
  totalElements: items.length,
  totalPages: 1,
});

beforeEach(() => {
  mockList.mockResolvedValue(pageOf([transferPending]));
  mockMarkAllRead.mockResolvedValue(undefined);
  mockConfirm.mockResolvedValue(undefined);
  mockReject.mockResolvedValue(undefined);
});

afterEach(() => {
  vi.clearAllMocks();
});

describe("NotificationsPage", () => {
  it("renderiza una notificación transfer_pending con título, cuerpo y ambos botones de acción", async () => {
    render(<NotificationsPage />);

    expect(await screen.findByText("Transferencia pendiente de verificación")).toBeInTheDocument();
    expect(screen.getByText(/Ana Gómez reservó Corte/)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /confirmar pago/i })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /^rechazar$/i })).toBeInTheDocument();
  });

  it("muestra el contador de no leídas y el botón 'Marcar todas como leídas'", async () => {
    render(<NotificationsPage />);

    expect(await screen.findByText(/1 sin leer/)).toBeInTheDocument();
    const markAllBtn = screen.getByRole("button", { name: /marcar todas como leídas/i });
    fireEvent.click(markAllBtn);

    await waitFor(() => expect(mockMarkAllRead).toHaveBeenCalledTimes(1));
  });

  it("una notificación transfer_pending ya resuelta (actionRequired=false) no muestra los botones", async () => {
    mockList.mockResolvedValue(pageOf([transferResolved]));

    render(<NotificationsPage />);

    expect(await screen.findByText("Transferencia pendiente de verificación")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /confirmar pago/i })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /^rechazar$/i })).not.toBeInTheDocument();
  });

  it("una notificación de tipo turno no muestra los botones de transferencia", async () => {
    mockList.mockResolvedValue(pageOf([turnoNotif]));

    render(<NotificationsPage />);

    expect(await screen.findByText("Turno cancelado por el cliente")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /confirmar pago/i })).not.toBeInTheDocument();
  });

  it("al click en 'Confirmar pago' invoca appointmentsApi.confirmTransfer con el appointmentId y recarga", async () => {
    render(<NotificationsPage />);

    fireEvent.click(await screen.findByRole("button", { name: /confirmar pago/i }));

    await waitFor(() => expect(mockConfirm).toHaveBeenCalledWith(77));
    await waitFor(() => expect(mockList).toHaveBeenCalledTimes(2));
  });

  it("al click en 'Rechazar' abre el modal y al confirmar invoca appointmentsApi.rejectTransfer con el motivo", async () => {
    render(<NotificationsPage />);

    fireEvent.click(await screen.findByRole("button", { name: /^rechazar$/i }));

    expect(await screen.findByRole("dialog")).toBeInTheDocument();
    const textarea = screen.getByLabelText(/motivo/i) as HTMLTextAreaElement;
    fireEvent.change(textarea, { target: { value: "no entró el depósito" } });
    fireEvent.click(screen.getByRole("button", { name: /^rechazar pago$/i }));

    await waitFor(() => expect(mockReject).toHaveBeenCalledWith(77, "no entró el depósito"));
  });

  it("si no hay notificaciones muestra el mensaje vacío y oculta 'Marcar todas como leídas'", async () => {
    mockList.mockResolvedValue(pageOf([]));

    render(<NotificationsPage />);

    expect(await screen.findByText(/Sin notificaciones/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /marcar todas como leídas/i })).not.toBeInTheDocument();
    expect(screen.getByText(/Estás al día/)).toBeInTheDocument();
  });

  it("si rejectTransfer falla, cierra el modal de rechazo y muestra modal de error con el mensaje del backend", async () => {
    mockReject.mockRejectedValue(
      new ApiError(409, "El turno no está pendiente por transferencia."),
    );

    render(<NotificationsPage />);
    fireEvent.click(await screen.findByRole("button", { name: /^rechazar$/i }));
    fireEvent.click(await screen.findByRole("button", { name: /^rechazar pago$/i }));

    const errorDialog = await screen.findByRole("alertdialog");
    expect(errorDialog).toHaveTextContent("El turno no está pendiente por transferencia.");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("si confirmTransfer falla, muestra modal de error con el mensaje del backend (sin alert nativo)", async () => {
    mockConfirm.mockRejectedValue(new ApiError(409, "Turno cancelado."));

    render(<NotificationsPage />);
    fireEvent.click(await screen.findByRole("button", { name: /confirmar pago/i }));

    const errorDialog = await screen.findByRole("alertdialog");
    expect(errorDialog).toHaveTextContent("Turno cancelado.");
  });

  it("el modal de error se cierra al click en 'Entendido'", async () => {
    mockConfirm.mockRejectedValue(new ApiError(500, "Error interno."));

    render(<NotificationsPage />);
    fireEvent.click(await screen.findByRole("button", { name: /confirmar pago/i }));

    const errorDialog = await screen.findByRole("alertdialog");
    fireEvent.click(within(errorDialog).getByRole("button", { name: /entendido/i }));

    await waitFor(() => expect(screen.queryByRole("alertdialog")).not.toBeInTheDocument());
  });

  it("para errores que no son ApiError igual muestra mensaje genérico", async () => {
    mockReject.mockRejectedValue(new Error("network down"));

    render(<NotificationsPage />);
    fireEvent.click(await screen.findByRole("button", { name: /^rechazar$/i }));
    fireEvent.click(await screen.findByRole("button", { name: /^rechazar pago$/i }));

    const errorDialog = await screen.findByRole("alertdialog");
    expect(errorDialog).toHaveTextContent("network down");
  });
});
