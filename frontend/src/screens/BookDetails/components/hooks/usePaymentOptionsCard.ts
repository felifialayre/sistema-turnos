import { useEffect, useState } from "react";

import {
  readPublicBookingDraft,
  readPublicBookingProvider,
  savePublicBookingDraft,
} from "@/screens/PublicHome/publicBookingStorage";

export function usePaymentOptionsCard() {
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  const serviceDetail = provider?.services.find((s) => s.id === draft.serviceId) ?? provider?.services[0];
  const isDepositRequired = serviceDetail?.depositRequired === true;

  const [selectedOption, setSelectedOption] = useState<"deposit" | "full" | "local">(
    draft.payOption ?? (isDepositRequired ? "deposit" : "local"),
  );

  useEffect(() => {
    if (!draft.payOption) {
      savePublicBookingDraft({ payOption: selectedOption });
    }
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    savePublicBookingDraft({ payOption: selectedOption });
  }, [selectedOption]);

  const totalPrice = serviceDetail ? Number(serviceDetail.price) : 0;

  const depositAmount = serviceDetail?.depositAmount
    ? Number(serviceDetail.depositAmount)
    : serviceDetail?.depositPercentage
      ? Math.round((totalPrice * Number(serviceDetail.depositPercentage)) / 100)
      : Math.round(totalPrice * 0.3);

  const depositPct = serviceDetail?.depositPercentage
    ? Math.round(Number(serviceDetail.depositPercentage))
    : serviceDetail?.depositAmount
      ? Math.round((Number(serviceDetail.depositAmount) / totalPrice) * 100)
      : 30;

  const remaining = totalPrice - depositAmount;

  return { selectedOption, setSelectedOption, isDepositRequired, totalPrice, depositAmount, depositPct, remaining };
}

export type UsePaymentOptionsCardReturn = ReturnType<typeof usePaymentOptionsCard>;
