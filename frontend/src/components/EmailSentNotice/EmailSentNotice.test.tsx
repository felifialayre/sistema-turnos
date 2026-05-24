import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it } from "vitest";

import EmailSentNotice from "./EmailSentNotice";

describe("EmailSentNotice", () => {
  it("muestra el título y el email al que se envió la confirmación", () => {
    render(
      <MemoryRouter>
        <EmailSentNotice email="ana@test.com" loginTo="/login" />
      </MemoryRouter>,
    );

    expect(screen.getByText("Revisá tu email")).toBeInTheDocument();
    expect(screen.getByText("ana@test.com")).toBeInTheDocument();
  });

  it("el link de iniciar sesión apunta al destino indicado", () => {
    render(
      <MemoryRouter>
        <EmailSentNotice email="ana@test.com" loginTo="/cliente/login?slug=peluqueria" />
      </MemoryRouter>,
    );

    const link = screen.getByRole("link", { name: /iniciá sesión/i });
    expect(link).toHaveAttribute("href", "/cliente/login?slug=peluqueria");
  });
});
