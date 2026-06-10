import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("@/services/apiClient", () => ({
  api: { get: vi.fn() },
  ApiError: class ApiError extends Error {
    status: number;
    constructor(status: number, msg: string) {
      super(msg);
      this.status = status;
    }
  },
}));

vi.mock("@/models/auth/AuthContext", () => ({
  useAuth: () => ({ user: null }),
  useClientAuth: () => ({ user: null, logout: vi.fn() }),
}));

import { ApiError, api } from "@/services/apiClient";
import PublicHomePage from "./PublicHomePage";

function renderAt(slug: string) {
  return render(
    <MemoryRouter initialEntries={[`/p/${slug}`]}>
      <Routes>
        <Route path="/p/:slug" element={<PublicHomePage />} />
      </Routes>
    </MemoryRouter>,
  );
}

const baseProvider = {
  name: "Juan",
  rubro: "Peluquería",
  activeServicesCount: 1,
  services: [
    {
      id: 1,
      name: "Corte",
      durationMinutes: 30,
      price: "1000",
    },
  ],
};

describe("PublicHomePage — filtro de horario del local", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it("con bookingReady=false muestra el cartel y deshabilita Reservar", async () => {
    (api.get as unknown as ReturnType<typeof vi.fn>).mockResolvedValueOnce({
      ...baseProvider,
      bookingReady: false,
    });

    renderAt("juan");

    await waitFor(() => screen.getByText(/no configuró/i));
    expect(screen.getByText(/no configuró/i)).toBeInTheDocument();

    const btn = screen.getByRole("button", { name: /reservar/i });
    expect(btn).toBeDisabled();
  });

  it("con bookingReady=true no muestra el cartel y permite reservar (link, no botón deshabilitado)", async () => {
    (api.get as unknown as ReturnType<typeof vi.fn>).mockResolvedValueOnce({
      ...baseProvider,
      bookingReady: true,
    });

    renderAt("juan");

    await waitFor(() => screen.getByText(/Servicios disponibles/i));

    expect(screen.queryByText(/no configuró/i)).not.toBeInTheDocument();

    // Cuando bookingReady=true se renderiza un <Link>, no un <button> deshabilitado.
    const link = screen.getByRole("link", { name: /reservar/i });
    expect(link).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /reservar/i })).not.toBeInTheDocument();
  });
});

describe("PublicHomePage — carga pública sin sesión", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it("pide el perfil público con auth: false para no mandar una sesión vencida", async () => {
    (api.get as unknown as ReturnType<typeof vi.fn>).mockResolvedValueOnce({
      ...baseProvider,
      bookingReady: true,
    });

    renderAt("juan");

    await waitFor(() => expect(api.get).toHaveBeenCalled());

    expect(api.get).toHaveBeenCalledWith("/public/providers/juan", { auth: false });
  });

  it("muestra un mensaje de error en vez de quedar en blanco cuando la carga falla", async () => {
    (api.get as unknown as ReturnType<typeof vi.fn>).mockRejectedValueOnce(new ApiError(401, "Sesión expirada."));

    renderAt("juan");

    await waitFor(() => screen.getByText(/no pudimos cargar/i));
    expect(screen.getByRole("button", { name: /reintentar/i })).toBeInTheDocument();
  });
});
