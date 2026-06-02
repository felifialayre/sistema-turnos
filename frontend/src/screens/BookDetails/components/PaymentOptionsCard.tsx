import { useEffect, useState } from "react";

import {
  readPublicBookingDraft,
  readPublicBookingProvider,
  savePublicBookingDraft,
} from "@/screens/PublicHome/publicBookingStorage";

export default function PaymentOptionsCard() {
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

  return (
    <div className="pt-card">
      <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16 }}>Opciones de pago</div>

      {isDepositRequired ? (
        <>
          <div style={{ marginBottom: 12 }}>
            <label style={{ display: "flex", gap: 10, cursor: "pointer" }}>
              <input
                type="radio"
                name="paymentOption"
                checked={selectedOption === "deposit"}
                onChange={() => setSelectedOption("deposit")}
              />
              <div>
                <div style={{ fontWeight: 600, fontSize: 14 }}>
                  Pagar seña ahora — ${depositAmount.toLocaleString("es-AR")}
                </div>
                <div className="pt-text-muted" style={{ fontSize: 13 }}>
                  {depositPct}% del total. El resto (${remaining.toLocaleString("es-AR")}) lo pagás al llegar.
                </div>
              </div>
            </label>
          </div>

          <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 12, marginTop: 12 }}>
            <label style={{ display: "flex", gap: 10, cursor: "pointer" }}>
              <input
                type="radio"
                name="paymentOption"
                checked={selectedOption === "full"}
                onChange={() => setSelectedOption("full")}
              />
              <div>
                <div style={{ fontWeight: 600, fontSize: 14 }}>
                  Pagar total ahora — ${totalPrice.toLocaleString("es-AR")}
                </div>
                <div className="pt-text-muted" style={{ fontSize: 13 }}>
                  Pago completo por adelantado, sin cargo al llegar.
                </div>
              </div>
            </label>
          </div>
        </>
      ) : (
        <>
          <div style={{ marginBottom: 12 }}>
            <label style={{ display: "flex", gap: 10, cursor: "pointer" }}>
              <input
                type="radio"
                name="paymentOption"
                checked={selectedOption === "local"}
                onChange={() => setSelectedOption("local")}
              />
              <div>
                <div style={{ fontWeight: 600, fontSize: 14 }}>Reservar (pagar en el local)</div>
                <div className="pt-text-muted" style={{ fontSize: 13 }}>
                  Sin pago previo. El total de ${totalPrice.toLocaleString("es-AR")} se abona al llegar.
                </div>
              </div>
            </label>
          </div>

          <div style={{ borderTop: "1px solid var(--pt-gray-200)", paddingTop: 12, marginTop: 12 }}>
            <label style={{ display: "flex", gap: 10, cursor: "pointer" }}>
              <input
                type="radio"
                name="paymentOption"
                checked={selectedOption === "full"}
                onChange={() => setSelectedOption("full")}
              />
              <div>
                <div style={{ fontWeight: 600, fontSize: 14 }}>
                  Pagar total ahora — ${totalPrice.toLocaleString("es-AR")}
                </div>
                <div className="pt-text-muted" style={{ fontSize: 13 }}>
                  Pago por adelantado. Asegurá tu turno ya.
                </div>
              </div>
            </label>
          </div>
        </>
      )}
    </div>
  );
}