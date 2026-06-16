import type { PaymentStrategy, StrategyActions, StrategyContext } from "./types";

export class MercadoPagoStrategy implements PaymentStrategy {
  readonly id = "mp";

  async process(_ctx: StrategyContext, actions: StrategyActions): Promise<void> {
    actions.navigate("/pago/mercado-pago");
  }

  getButtonLabel(amount: number, isSubmitting: boolean): string {
    if (isSubmitting) return "Procesando reserva...";
    return `Pagar $${amount.toLocaleString("es-AR")} con Mercado Pago →`;
  }
}
