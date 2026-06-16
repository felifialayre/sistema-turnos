import type { PaymentStrategy, StrategyActions, StrategyContext } from "./types";

export class MockCardStrategy implements PaymentStrategy {
  readonly id = "mock";

  async process(ctx: StrategyContext, actions: StrategyActions): Promise<void> {
    actions.setSubmitting(true);
    try {
      const result = await actions.confirmAppointment(ctx.cardCode);
      if (result) {
        actions.saveAndNavigate({
          id: result.externalId || `MOCK-${Math.random().toString(36).substring(2, 11).toUpperCase()}`,
          status: "APPROVED",
          message: result.message || "Pago aprobado vía Simulador de Tarjetas",
          method: "CARD",
          last4: "4242",
        });
      }
    } catch {
      actions.showError("Error", "Hubo un error al procesar el pago. Intentá de nuevo.");
    } finally {
      actions.setSubmitting(false);
    }
  }

  getButtonLabel(_amount: number, isSubmitting: boolean): string {
    return isSubmitting ? "Procesando reserva..." : "Pagar con tarjeta de prueba →";
  }
}
