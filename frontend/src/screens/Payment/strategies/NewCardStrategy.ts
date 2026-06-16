import type { PaymentStrategy, StrategyActions, StrategyContext } from "./types";

export class NewCardStrategy implements PaymentStrategy {
  readonly id = "new";

  async process(ctx: StrategyContext, actions: StrategyActions): Promise<void> {
    actions.markAllCardFieldsTouched();
    if (ctx.hasNewCardErrors) return;

    actions.setSubmitting(true);
    try {
      const result = await actions.confirmAppointment();
      if (!result) {
        actions.setSubmitting(false);
        return;
      }
      actions.setPendingNewCard(ctx.newCardData);
      actions.showSaveModal();
      actions.setSubmitting(false);
    } catch {
      actions.showError("Error", "Hubo un error al procesar el pago. Intentá de nuevo.");
      actions.setSubmitting(false);
    }
  }

  getButtonLabel(amount: number, isSubmitting: boolean): string {
    return isSubmitting ? "Procesando reserva..." : `Pagar $${amount.toLocaleString("es-AR")} con tarjeta →`;
  }
}
