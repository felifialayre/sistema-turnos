export interface PublicBookingProvider {
  slug: string;
  name: string;
  rubro: string;
  publicBookingUrl?: string;
  activeServicesCount: number;
  transferAlias?: string | null;
  services: Array<{
    id: number;
    name: string;
    durationMinutes: number;
    price: string;
    depositRequired?: boolean;
    depositPercentage?: string | null;
    depositAmount?: string | null;
  }>;
}

export interface PublicBookingDraft {
  serviceId?: number;
  serviceName?: string;
  servicePrice?: string;
  employeeId?: number | null;
  employeeName?: string;
  date?: string;
  dateLabel?: string;
  time?: string;
  clientName?: string;
  clientLastName?: string;
  clientEmail?: string;
  clientPhone?: string;
  telegramChatId?: number;
  holdToken?: string;
  holdExpiresAt?: string;
  payOption?: "deposit" | "full" | "local";
  paymentReceiptId?: string;
  paymentReceiptStatus?: "APPROVED" | "REJECTED_INSUFFICIENT_FUNDS" | "REJECTED_OTHER" | "REJECTED_CARD";
  paymentReceiptAmount?: number;
  paymentReceiptMethod?: "MERCADO_PAGO" | "CARD" | "TRANSFER" | "CASH";
  paymentCardLast4?: string;
  paymentCardCvv?: string;
  paymentReceiptMessage?: string;
  paymentReceiptCreatedAt?: string;
}

const KEY = "turnosapp_public_booking_provider";
const DRAFT_KEY = "turnosapp_public_booking_draft";

export function savePublicBookingProvider(provider: PublicBookingProvider) {
  localStorage.setItem(KEY, JSON.stringify(provider));
}

export function readPublicBookingProvider(): PublicBookingProvider | null {
  try {
    const raw = localStorage.getItem(KEY);
    return raw ? (JSON.parse(raw) as PublicBookingProvider) : null;
  } catch {
    return null;
  }
}

export function savePublicBookingDraft(patch: Partial<PublicBookingDraft>) {
  const current = readPublicBookingDraft();
  localStorage.setItem(DRAFT_KEY, JSON.stringify({ ...current, ...patch }));
}

export function readPublicBookingDraft(): PublicBookingDraft {
  try {
    const raw = localStorage.getItem(DRAFT_KEY);
    return raw ? (JSON.parse(raw) as PublicBookingDraft) : {};
  } catch {
    return {};
  }
}

export function clearPublicBookingHold() {
  const draft = readPublicBookingDraft();
  delete draft.holdToken;
  delete draft.holdExpiresAt;
  localStorage.setItem(DRAFT_KEY, JSON.stringify(draft));
}
