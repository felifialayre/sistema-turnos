export const UserRole = {
  ADMIN: "ADMIN",
  USER: "USER",
} as const;
export type UserRole = (typeof UserRole)[keyof typeof UserRole];

export const PaymentStatus = {
  NONE: "NONE",
  PENDING: "PENDING",
  DEPOSIT_PAID: "DEPOSIT_PAID",
  FULL_PAID: "FULL_PAID",
} as const;
export type PaymentStatus = (typeof PaymentStatus)[keyof typeof PaymentStatus];

export const PaymentMethod = {
  MERCADO_PAGO: "MERCADO_PAGO",
  CARD: "CARD",
  TRANSFER: "TRANSFER",
  CASH: "CASH",
} as const;
export type PaymentMethod = (typeof PaymentMethod)[keyof typeof PaymentMethod];

export const CancellationActor = {
  CLIENT: "CLIENT",
  PROVIDER: "PROVIDER",
  SYSTEM: "SYSTEM",
} as const;
export type CancellationActor = (typeof CancellationActor)[keyof typeof CancellationActor];

export const PaymentResultStatus = {
  APPROVED: "APPROVED",
  REJECTED_INSUFFICIENT_FUNDS: "REJECTED_INSUFFICIENT_FUNDS",
  REJECTED_OTHER: "REJECTED_OTHER",
  REJECTED_CARD: "REJECTED_CARD",
} as const;
export type PaymentResultStatus = (typeof PaymentResultStatus)[keyof typeof PaymentResultStatus];

export const MockCardCode = {
  APRO: "APRO",
  OTHE: "OTHE",
  FUND: "FUND",
  WALLET: "WALLET",
} as const;
export type MockCardCode = (typeof MockCardCode)[keyof typeof MockCardCode];
