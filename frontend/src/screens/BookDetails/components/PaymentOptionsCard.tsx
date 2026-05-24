import { useState } from "react";
import { useNavigate } from "react-router-dom";

import { clearPublicBookingHold, readPublicBookingDraft, readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";
import { api, ApiError } from "@/services/apiClient";

export type PaymentMode = "deposit" | "full" | "onsite";

interface PaymentOptionsCardProps {
  selected: PaymentMode;
  onSelect: (mode: PaymentMode) => void;
}

export default function PaymentOptionsCard({ selected: _selected, onSelect: _onSelect }: Partial<PaymentOptionsCardProps> = {}) {
  const navigate = useNavigate();
  const provider = readPublicBookingProvider();
  const draft = readPublicBookingDraft();

  const service = provider?.services.find((s) => s.id === draft.serviceId)
    ?? provider?.services[0];

  const [internalSelected, setInternalSelected] = useState<PaymentMode | null>(_selected ?? null);
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const selected = _selected ?? internalSelected;
  const onSelect = _onSelect ?? setInternalSelected;

  const totalPrice = service ? Number(service.price) : 0;
  const depositAmount = service?.depositAmount
    ? Number(service.depositAmount)
    : service?.depositPercentage
      ? Math.round(totalPrice * Number(service.depositPercentage) / 100)
      : Math.round(totalPrice * 0.3);

  const OPTIONS: { id: PaymentMode; title: string; desc: string }[] = [
    ...(service?.depositRequired
      ? [{ id: "deposit" as PaymentMode, title: `Pagar seña ahora — $${depositAmount.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`, desc: `El resto ($${(totalPrice - depositAmount).toLocaleString("es-AR", { minimumFractionDigits: 2 })}) lo pagás al llegar.` }]
      : []),
    { id: "full", title: `Pagar total ahora — $${totalPrice.toLocaleString("es-AR", { minimumFractionDigits: 2 })}`, desc: "Pago completo por adelantado, sin cargo al llegar." },
    { id: "onsite", title: "Pagar al llegar", desc: "Sin pago previo. Efectivo o digital al momento del turno." },
  ];

  const createOnsiteAppointment = async () => {
    setError("");
    if (!provider?.slug || !draft.serviceId || !draft.date || !draft.time || !draft.clientName || (!draft.clientEmail && !draft.clientPhone)) {
      setError("Completá nombre y al menos un contacto antes de confirmar.");
      return;
    }

    setSubmitting(true);
    try {
      const storedChatId = localStorage.getItem("temp_telegram_chat_id");
      const chatId = storedChatId ? parseInt(storedChatId, 10) : undefined;

      const holdQuery = draft.holdToken ? `?holdToken=${encodeURIComponent(draft.holdToken)}` : "";
      await api.post(
        `/public/providers/${provider.slug}/appointments${holdQuery}`,
        {
          catalogServiceId: draft.serviceId,
          employeeId: draft.employeeId ?? null,
          date: draft.date,
          startTime: draft.time,
          clientName: draft.clientName,
          clientLastName: draft.clientLastName || null,
          clientEmail: draft.clientEmail || null,
          clientPhone: draft.clientPhone || null,
          internalNote: "Reserva web - pago al llegar",
          telegramChatId: chatId,
        },
        { auth: false },
      );

      if (storedChatId) {
        localStorage.removeItem("temp_telegram_chat_id");
      }

      clearPublicBookingHold();
      navigate("/reserva/confirmada", { replace: true });
    } catch (err) {
      if (err instanceof ApiError && (err.status === 410 || err.status === 409)) {
        clearPublicBookingHold();
        navigate("/reservar/horario", { replace: true });
        return;
      }
      setError(err instanceof Error ? err.message : "No se pudo confirmar la reserva.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="pt-card">
      <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16 }}>Método de pago</div>
      {OPTIONS.map((opt) => {
        const isSel = opt.id === selected;
        return (
          <div
            key={opt.id}
            onClick={() => onSelect(opt.id)}
            style={{
              display: "flex",
              alignItems: "flex-start",
              gap: 14,
              padding: 16,
              border: `1.5px solid ${isSel ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
              background: isSel ? "var(--pt-teal-light)" : "white",
              borderRadius: "var(--pt-radius-sm)",
              cursor: "pointer",
              marginBottom: 10,
            }}
          >
            <input type="radio" name="payment" checked={isSel} readOnly style={{ accentColor: "var(--pt-teal)", marginTop: 2 }} />
            <div>
              <div style={{ fontWeight: 600, fontSize: 14 }}>{opt.title}</div>
              <div className="pt-text-muted" style={{ fontSize: 13, marginTop: 2 }}>{opt.desc}</div>
            </div>
          </div>
        );
      })}

      {error && (
        <div className="alert alert-danger py-2" role="alert" style={{ fontSize: 13 }}>
          {error}
        </div>
      )}

      <button
        type="button"
        className="pt-btn pt-btn-primary pt-btn-full pt-btn-lg"
        style={{ marginTop: 8 }}
        disabled={submitting}
        onClick={() => {
          if (!selected) {
            setError("Por favor, seleccioná un método de pago antes de continuar.");
            return;
          }
          if (selected === "onsite") {
            createOnsiteAppointment();
            return;
          }
          navigate("/pago");
        }}
      >
        {submitting ? "Confirmando..." : selected === "onsite" ? "Confirmar reserva →" : "Confirmar y pagar →"}
      </button>
    </div>
  );
}
