import { useCallback, useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";

import PublicShell from "@/components/PublicLayout/PublicShell";
import StepBar from "@/components/PublicLayout/StepBar";
import WizardHeader from "@/components/PublicLayout/WizardHeader";
import {
  clearPublicBookingHold,
  readPublicBookingDraft,
  readPublicBookingProvider,
  savePublicBookingDraft,
} from "@/screens/PublicHome/publicBookingStorage";
import { publicBookingApi } from "@/services/publicBookingApi";

import PaymentOptionsCard from "./components/PaymentOptionsCard";
import PersonalInfoCard from "./components/PersonalInfoCard";
import ReservationSummary from "./components/ReservationSummary";
import { formatCountdown, useSlotHoldCountdown } from "./hooks/useSlotHoldCountdown";

export default function BookDetailsPage() {
  const navigate = useNavigate();
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  const [expired, setExpired] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const [isConfirmed, setIsConfirmed] = useState(false);

  const service = provider?.services.find((s) => s.id === draft.serviceId) ?? provider?.services[0];

  const isDepositRequired = service?.depositRequired === true;

  const keepHoldRef = useRef(false);

  const releaseCurrentHold = useCallback(() => {
    const { holdToken } = readPublicBookingDraft();
    if (provider?.slug && holdToken) {
      publicBookingApi.releaseHold(provider.slug, holdToken).catch(() => {});
    }
  }, [provider?.slug]);

  const handleExpire = useCallback(() => {
    releaseCurrentHold();
    clearPublicBookingHold();
    setExpired(true);
  }, [releaseCurrentHold]);

  const remaining = useSlotHoldCountdown(draft.holdExpiresAt, handleExpire);

  useEffect(() => {
    return () => {
      if (keepHoldRef.current) return;
      releaseCurrentHold();
      clearPublicBookingHold();
    };
  }, [releaseCurrentHold]);

  useEffect(() => {
    if (isConfirmed) return;

    if (!expired && (!draft.holdToken || !draft.holdExpiresAt)) {
      navigate("/reservar/horario", { replace: true });
    }
  }, [expired, draft.holdToken, draft.holdExpiresAt, navigate, isConfirmed]);

  useEffect(() => {
    if (!provider?.slug || !draft.holdToken) return;
    publicBookingApi.getHold(provider.slug, draft.holdToken).catch(() => handleExpire());
  }, [provider?.slug, draft.holdToken, handleExpire]);

  const handleContinue = async () => {
    const freshDraft = readPublicBookingDraft();
    const shouldPay = isDepositRequired || freshDraft.payOption === "full";

    if (shouldPay) {
      keepHoldRef.current = true;
      navigate("/pago");
      return;
    }

    // "local" option: confirm appointment with no online payment
    if (!provider?.slug || !freshDraft.serviceId || !freshDraft.date || !freshDraft.time || !freshDraft.clientName) {
      alert("Faltan datos obligatorios para confirmar la reserva. Por favor, completá tus datos.");
      return;
    }

    setIsSubmitting(true);
    try {
      const service = provider.services.find((s) => s.id === freshDraft.serviceId) ?? provider.services[0];
      const totalPrice = service ? Number(service.price) : 0;

      await publicBookingApi.createAppointment(provider.slug, {
        catalogServiceId: freshDraft.serviceId,
        employeeId: freshDraft.employeeId ?? null,
        date: freshDraft.date,
        startTime: freshDraft.time,
        clientName: freshDraft.clientName,
        clientLastName: freshDraft.clientLastName,
        clientEmail: freshDraft.clientEmail,
        clientPhone: freshDraft.clientPhone,
        telegramChatId: freshDraft.telegramChatId,
        holdToken: freshDraft.holdToken,
        paymentStatus: "PENDING",
        amountPaid: 0,
        paymentMethod: "CASH",
      });

      // Build a local receipt so the confirmation page knows it's a "pay at location" booking
      const txId = `CASH-${Math.random().toString(36).substring(2, 11).toUpperCase()}`;
      savePublicBookingDraft({
        paymentReceiptId: txId,
        paymentReceiptStatus: "APPROVED",
        paymentReceiptMethod: "CASH",
        paymentReceiptMessage: `Reserva sin pago previo. Abonás $${totalPrice.toLocaleString("es-AR")} al llegar al local.`,
        paymentReceiptCreatedAt: new Date().toISOString(),
      });

      keepHoldRef.current = true;
      setIsConfirmed(true);
      clearPublicBookingHold();
      navigate("/reserva/confirmada");
    } catch (error) {
      console.error("Error al crear la reserva", error);
      alert("Hubo un error al confirmar la reserva. Por favor, intentá nuevamente o el horario ya no está disponible.");
    } finally {
      setIsSubmitting(false);
    }
  };

  if (expired) {
    return (
      <PublicShell authenticated>
        <div className="pt-container">
          <div className="pt-card" style={{ maxWidth: 520, margin: "48px auto", textAlign: "center" }}>
            <div style={{ fontSize: 18, fontWeight: 700, marginBottom: 8 }}>Tu reserva temporal venció</div>
            <p className="pt-text-muted" style={{ marginBottom: 20 }}>
              El horario se liberó porque pasó el tiempo de reserva. Elegí otro horario para continuar.
            </p>
            <button
              type="button"
              className="pt-btn pt-btn-primary pt-btn-lg"
              onClick={() => navigate("/reservar/horario", { replace: true })}
            >
              Elegí otro horario
            </button>
          </div>
        </div>
      </PublicShell>
    );
  }

  return (
    <PublicShell authenticated>
      <div className="pt-container">
        <WizardHeader
          backTo="/reservar/horario"
          breadcrumb={`${provider?.name ?? "Prestador"} › Reservar`}
          title={isDepositRequired ? "Tus datos y pago" : "Tus datos y confirmación"}
        />
        <StepBar total={4} current={4} />

        {draft.holdExpiresAt && (
          <div className="alert alert-info py-2" role="status" style={{ fontSize: 13, marginBottom: 16 }}>
            ⏳ Tu horario queda reservado por <strong>{formatCountdown(remaining)}</strong> mientras completás tus
            datos.
          </div>
        )}

        <div className="pt-grid-wizard">
          <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
            <p className="pt-text-muted" style={{ marginBottom: 4 }}>
              Paso 4 de 4 ·{" "}
              {isDepositRequired ? "Completá tus datos para continuar" : "Completá tus datos para confirmar"}
            </p>

            <PersonalInfoCard />

            <PaymentOptionsCard />

            <div style={{ display: "flex", justifyContent: "flex-end", marginTop: 4 }}>
              <button
                className="pt-btn pt-btn-primary pt-btn-lg"
                style={{ width: "100%" }}
                onClick={handleContinue}
                disabled={isSubmitting}
              >
                {isSubmitting
                  ? "Procesando reserva..."
                  : isDepositRequired || readPublicBookingDraft().payOption === "full"
                    ? "Continuar al pago →"
                    : "Confirmar reserva ✓"}
              </button>
            </div>
          </div>
          <ReservationSummary />
        </div>
      </div>
    </PublicShell>
  );
}
