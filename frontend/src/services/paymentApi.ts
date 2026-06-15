import { api } from "@/services/apiClient";
import type { MockCardCode, PaymentResultStatus } from "@/models/enums";

export type { MockCardCode };

export interface MockPaymentResponse {
  externalId: string;
  status: PaymentResultStatus;
  amount: number;
  simulatedCard: MockCardCode;
  walletBalanceAfter: number;
  message: string;
}

export interface WalletInfo {
  email: string;
  balance: number;
}

export const paymentApi = {
  charge: async (params: {
    amount: number;
    cardCode?: MockCardCode;
    appointmentId?: number | null;
    payerEmail?: string;
  }): Promise<MockPaymentResponse> => {
    const qs = params.payerEmail ? `?payerEmail=${encodeURIComponent(params.payerEmail)}` : "";
    return api.post(`/payments/mock/charge${qs}`, {
      amount: params.amount,
      cardCode: params.cardCode ?? null,
      appointmentId: params.appointmentId ?? null,
    });
  },

  getWallet: async (payerEmail?: string): Promise<WalletInfo> => {
    const qs = payerEmail ? `?payerEmail=${encodeURIComponent(payerEmail)}` : "";
    return api.get(`/payments/mock/wallet${qs}`);
  },

  topUp: async (amount: number, payerEmail?: string): Promise<WalletInfo> => {
    const qs = payerEmail ? `?payerEmail=${encodeURIComponent(payerEmail)}` : "";
    return api.post(`/payments/mock/wallet/topup${qs}`, { amount });
  },
};
