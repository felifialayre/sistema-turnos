import { cvvMatchesCard } from "@/services/savedCardsStorage";

import { validateCvv } from "./cardValidation";
import type { PaymentStrategy, StrategyActions, StrategyContext } from "./types";

export class SavedCardStrategy implements PaymentStrategy {
  readonly id = "saved";

  async process(ctx: StrategyContext, actions: StrategyActions): Promise<void> {
    const { selectedSavedCard, savedCvv } = ctx;

    actions.markSavedCvvTouched();
    if (!selectedSavedCard || validateCvv(savedCvv)) return;

    actions.setSubmitting(true);
    try {
      const match = await cvvMatchesCard(selectedSavedCard, savedCvv);
      if (!match) {
        actions.showError(
          "CVV incorrecto",
          `El CVV no coincide con la tarjeta terminada en ${selectedSavedCard.last4}.`,
        );
        actions.setSubmitting(false);
        return;
      }

      const result = await actions.confirmAppointment();
      if (result) {
        actions.saveAndNavigate({
          id: result.externalId || `CRD-${Math.random().toString(36).substring(2, 11).toUpperCase()}`,
          status: "APPROVED",
          message: "Pago con tarjeta de crédito guardada procesado exitosamente.",
          method: "CARD",
          last4: selectedSavedCard.last4,
        });
      }
    } catch {
      actions.showError("Error", "Hubo un error al procesar el pago. Intentá de nuevo.");
    } finally {
      actions.setSubmitting(false);
    }
  }

  getButtonLabel(amount: number, isSubmitting: boolean): string {
    return isSubmitting ? "Procesando reserva..." : `Pagar $${amount.toLocaleString("es-AR")} con tarjeta →`;
  }
}
