import { MercadoPagoStrategy } from "./MercadoPagoStrategy";
import { MockCardStrategy } from "./MockCardStrategy";
import { NewCardStrategy } from "./NewCardStrategy";
import { SavedCardStrategy } from "./SavedCardStrategy";
import { TransferStrategy } from "./TransferStrategy";
import type { PaymentStrategy } from "./types";

export const paymentStrategies: Record<string, PaymentStrategy> = {
  mp: new MercadoPagoStrategy(),
  transfer: new TransferStrategy(),
  mock: new MockCardStrategy(),
  saved: new SavedCardStrategy(),
  new: new NewCardStrategy(),
};

export type { PaymentStrategy, StrategyContext, StrategyActions, PaymentReceipt, NewCardData } from "./types";
export { validateCardNumber, validateCardName, validateExpiry, validateCvv } from "./cardValidation";
