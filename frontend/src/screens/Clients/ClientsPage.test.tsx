import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import ClientsPage from "./ClientsPage";

vi.mock("@/services/clientsApi", () => ({
  clientsApi: {
    list: vi.fn(),
    cancellations: vi.fn(),
  },
}));

import { clientsApi } from "@/services/clientsApi";

const mockList = clientsApi.list as ReturnType<typeof vi.fn>;
const mockCancellations = clientsApi.cancellations as ReturnType<typeof vi.fn>;

const cliente = {
  id: "juan@test.com",
  name: "Juan Pérez",
  email: "juan@test.com",
  phone: "111",
  visits: 3,
  lastVisit: "20/05/2026",
};

const listResponse = {
  content: [cliente],
  page: 0,
  size: 10,
  totalElements: 1,
  totalPages: 1,
};

beforeEach(() => {
  mockList.mockResolvedValue(listResponse);
});

afterEach(() => {
  vi.clearAllMocks();
});

describe("ClientsPage", () => {
  it("renderiza la lista de clientes con sus datos básicos", async () => {
    render(<ClientsPage />);
    expect(await screen.findByText("Juan Pérez")).toBeInTheDocument();
    expect(screen.getByText("juan@test.com")).toBeInTheDocument();
    expect(screen.getByText("111")).toBeInTheDocument();
    expect(screen.getByText("3")).toBeInTheDocument();
    expect(screen.getByText("20/05/2026")).toBeInTheDocument();
  });

  it("al click en 'Ver cancelaciones' abre el modal y muestra los chips de resumen", async () => {
    mockCancellations.mockResolvedValue({
      clientId: "juan@test.com",
      clientName: "Juan Pérez",
      total: 5,
      byClient: 3,
      byProvider: 2,
      cancellations: [],
    });

    render(<ClientsPage />);
    const verBtn = await screen.findByRole("button", { name: /ver cancelaciones/i });
    fireEvent.click(verBtn);

    await waitFor(() => {
      expect(screen.getByText(/Cancelaciones — Juan Pérez/)).toBeInTheDocument();
    });
    expect(await screen.findByText("Total: 5")).toBeInTheDocument();
    expect(screen.getByText("Por cliente: 3")).toBeInTheDocument();
    expect(screen.getByText("Por prestador: 2")).toBeInTheDocument();
  });

  it("muestra estado vacío cuando el cliente no tiene cancelaciones", async () => {
    mockCancellations.mockResolvedValue({
      clientId: "juan@test.com",
      clientName: "Juan Pérez",
      total: 0,
      byClient: 0,
      byProvider: 0,
      cancellations: [],
    });

    render(<ClientsPage />);
    fireEvent.click(await screen.findByRole("button", { name: /ver cancelaciones/i }));

    expect(await screen.findByText("Este cliente no tiene cancelaciones.")).toBeInTheDocument();
  });

  it("muestra cada cancelación con etiqueta Cliente/Prestador/Sistema según corresponda", async () => {
    mockCancellations.mockResolvedValue({
      clientId: "juan@test.com",
      clientName: "Juan Pérez",
      total: 3,
      byClient: 1,
      byProvider: 1,
      cancellations: [
        {
          appointmentId: 1,
          date: "2026-05-20",
          startTime: "10:00:00",
          endTime: "10:30:00",
          serviceName: "Corte",
          cancelledBy: "CLIENT",
          cancellationReason: "Se me complicó",
          cancelledAt: "2026-05-19T18:00:00",
        },
        {
          appointmentId: 2,
          date: "2026-05-15",
          startTime: "14:00:00",
          endTime: "14:45:00",
          serviceName: "Barba",
          cancelledBy: "PROVIDER",
          cancellationReason: null,
          cancelledAt: "2026-05-14T09:00:00",
        },
        {
          appointmentId: 3,
          date: "2026-05-10",
          startTime: "09:00:00",
          endTime: "09:30:00",
          serviceName: "Corte",
          cancelledBy: "SYSTEM",
          cancellationReason: null,
          cancelledAt: null,
        },
      ],
    });

    render(<ClientsPage />);
    fireEvent.click(await screen.findByRole("button", { name: /ver cancelaciones/i }));

    const modal = await screen.findByText(/Cancelaciones — Juan Pérez/);
    const modalContainer = modal.closest("div")!.parentElement!.parentElement!;

    expect(within(modalContainer).getByText("Cliente")).toBeInTheDocument();
    expect(within(modalContainer).getByText("Prestador")).toBeInTheDocument();
    expect(within(modalContainer).getByText("Sistema")).toBeInTheDocument();
    expect(within(modalContainer).getByText(/Se me complicó/)).toBeInTheDocument();
  });

  it("si la API de cancelaciones falla, el modal igual abre con datos vacíos", async () => {
    mockCancellations.mockRejectedValue(new Error("boom"));

    render(<ClientsPage />);
    fireEvent.click(await screen.findByRole("button", { name: /ver cancelaciones/i }));

    await waitFor(() => {
      expect(screen.getByText("Este cliente no tiene cancelaciones.")).toBeInTheDocument();
    });
    expect(screen.getByText("Total: 0")).toBeInTheDocument();
  });
});
