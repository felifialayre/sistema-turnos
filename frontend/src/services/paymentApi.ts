import { api } from "@/services/apiClient";

export type MockCardCode = "APRO" | "OTHE" | "FUND" | "WALLET";

export interface MockPaymentResponse {
  externalId: string;
  status: "APPROVED" | "REJECTED_INSUFFICIENT_FUNDS" | "REJECTED_OTHER" | "REJECTED_CARD";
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

  getWallet: async (): Promise<WalletInfo> => api.get(`/payments/mock/wallet`),

  topUp: async (amount: number): Promise<WalletInfo> => api.post(`/payments/mock/wallet/topup`, { amount }),
};
