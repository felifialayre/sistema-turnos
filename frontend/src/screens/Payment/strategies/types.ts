import type { MockPaymentResponse } from "@/services/paymentApi";
import type { MockCardCode } from "@/services/paymentApi";
import type { SavedCard } from "@/services/savedCardsStorage";
import type { PublicBookingDraft, PublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";
import type { PublicAppointmentCreatePayload } from "@/services/publicBookingApi";

export type { MockCardCode };

export interface PaymentReceipt {
  id: string;
  status: "APPROVED" | "REJECTED_INSUFFICIENT_FUNDS" | "REJECTED_OTHER" | "REJECTED_CARD";
  message: string;
  method: "CARD" | "TRANSFER" | "MERCADO_PAGO";
  last4?: string;
}

export interface NewCardData {
  number: string;
  name: string;
  expiry: string;
  cvv: string;
}

export interface StrategyContext {
  provider: PublicBookingProvider | null;
  draft: PublicBookingDraft;
  amountToPay: number;
  payingDeposit: boolean;
  transferReceipt: File | null;
  cardCode: MockCardCode;
  selectedSavedCard: SavedCard | null;
  savedCvv: string;
  newCardData: NewCardData;
  hasNewCardErrors: boolean;
}

export interface StrategyActions {
  setSubmitting: (v: boolean) => void;
  showError: (title: string, message: string) => void;
  saveAndNavigate: (receipt: PaymentReceipt) => void;
  navigate: (path: string) => void;
  markSavedCvvTouched: () => void;
  markAllCardFieldsTouched: () => void;
  setPendingNewCard: (card: NewCardData) => void;
  showSaveModal: () => void;
  confirmAppointment: (cardCode?: MockCardCode) => Promise<MockPaymentResponse | null>;
  createAppointment: (slug: string, payload: PublicAppointmentCreatePayload) => Promise<{ id: number }>;
  uploadReceipt: (appointmentId: number, file: File) => Promise<unknown>;
}

export interface PaymentStrategy {
  readonly id: string;
  process(ctx: StrategyContext, actions: StrategyActions): Promise<void>;
  getButtonLabel(amount: number, isSubmitting: boolean): string;
}
