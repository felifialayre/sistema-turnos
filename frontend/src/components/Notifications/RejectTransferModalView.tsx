import { MAX_REASON, type UseRejectTransferModalReturn } from "./hooks/useRejectTransferModal";

export default function RejectTransferModalView({
  open,
  loading,
  appointmentLabel,
  onClose,
  reason,
  setReason,
  textareaRef,
  handleSubmit,
}: UseRejectTransferModalReturn) {
  if (!open) return null;

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="reject-transfer-title"
      onClick={() => !loading && onClose()}
      style={{
        position: "fixed", inset: 0,
        background: "rgba(15, 23, 42, .55)",
        backdropFilter: "blur(4px)", WebkitBackdropFilter: "blur(4px)",
        zIndex: 10000, display: "flex", alignItems: "center", justifyContent: "center",
        padding: 16, animation: "rtm-fade .18s ease-out",
      }}
    >
      <form
        onClick={(e) => e.stopPropagation()}
        onSubmit={(e) => void handleSubmit(e)}
        style={{
          background: "#fff", borderRadius: 16, width: "100%", maxWidth: 460,
          boxShadow: "0 24px 60px rgba(2, 6, 23, .25)", overflow: "hidden",
          animation: "rtm-pop .22s cubic-bezier(.2,.9,.3,1.2)",
        }}
      >
        <div style={{ display: "flex", alignItems: "flex-start", gap: 14, padding: "20px 22px 8px" }}>
          <div aria-hidden style={{
            width: 44, height: 44, borderRadius: 12, background: "rgba(220, 38, 38, .10)",
            color: "#dc2626", display: "flex", alignItems: "center", justifyContent: "center",
            flexShrink: 0, fontSize: 22, lineHeight: 1,
          }}>
            ⚠
          </div>
          <div style={{ flexGrow: 1 }}>
            <h2 id="reject-transfer-title" style={{ margin: 0, fontSize: 18, fontWeight: 600, color: "var(--navy-900, #0f172a)", letterSpacing: "-.2px" }}>
              Rechazar pago por transferencia
            </h2>
            <p style={{ margin: "4px 0 0", fontSize: 13.5, color: "var(--gray-500, #64748b)", lineHeight: 1.45 }}>
              {appointmentLabel
                ? `Vas a rechazar la transferencia de ${appointmentLabel}.`
                : "Vas a rechazar esta transferencia."}{" "}
              El cliente recibirá una notificación con el motivo.
            </p>
          </div>
          <button type="button" onClick={onClose} disabled={loading} aria-label="Cerrar"
            style={{ background: "none", border: "none", cursor: loading ? "not-allowed" : "pointer", color: "var(--gray-400, #94a3b8)", fontSize: 22, lineHeight: 1, padding: 0, opacity: loading ? 0.5 : 1 }}>
            ×
          </button>
        </div>

        <div style={{ padding: "12px 22px 4px" }}>
          <label htmlFor="reject-reason" style={{ display: "block", fontSize: 13, fontWeight: 500, color: "var(--navy-900, #0f172a)", marginBottom: 6 }}>
            Motivo <span style={{ color: "var(--gray-400, #94a3b8)", fontWeight: 400 }}>(opcional)</span>
          </label>
          <textarea
            id="reject-reason"
            ref={textareaRef}
            value={reason}
            onChange={(e) => setReason(e.target.value.slice(0, MAX_REASON))}
            placeholder="Ej: No encontré el depósito en la cuenta."
            rows={3}
            disabled={loading}
            style={{
              width: "100%", resize: "vertical", minHeight: 84, padding: "10px 12px",
              borderRadius: 10, border: "1.5px solid var(--gray-200, #e2e8f0)", outline: "none",
              fontSize: 14, fontFamily: "inherit", color: "var(--navy-900, #0f172a)",
              background: loading ? "#f8fafc" : "#fff", transition: "border-color .15s, box-shadow .15s",
            }}
            onFocus={(e) => { e.currentTarget.style.borderColor = "var(--teal-400, #2dd4bf)"; e.currentTarget.style.boxShadow = "0 0 0 3px rgba(45,212,191,.18)"; }}
            onBlur={(e) => { e.currentTarget.style.borderColor = "var(--gray-200, #e2e8f0)"; e.currentTarget.style.boxShadow = "none"; }}
          />
          <div style={{ display: "flex", justifyContent: "flex-end", fontSize: 12, color: "var(--gray-400, #94a3b8)", marginTop: 4 }}>
            {reason.length}/{MAX_REASON}
          </div>
        </div>

        <div style={{ display: "flex", justifyContent: "flex-end", gap: 8, padding: "8px 22px 20px" }}>
          <button type="button" onClick={onClose} disabled={loading}
            style={{ padding: "9px 16px", borderRadius: 10, border: "1.5px solid var(--gray-200, #e2e8f0)", background: "#fff", color: "var(--navy-900, #0f172a)", fontSize: 14, fontWeight: 500, cursor: loading ? "not-allowed" : "pointer", opacity: loading ? 0.6 : 1 }}>
            Cancelar
          </button>
          <button type="submit" disabled={loading}
            style={{
              padding: "9px 18px", borderRadius: 10, border: "none",
              background: loading ? "rgba(220,38,38,.6)" : "linear-gradient(180deg, #ef4444, #dc2626)",
              color: "#fff", fontSize: 14, fontWeight: 600, cursor: loading ? "wait" : "pointer",
              boxShadow: "0 6px 14px rgba(220,38,38,.25)", minWidth: 132,
            }}>
            {loading ? "Rechazando…" : "Rechazar pago"}
          </button>
        </div>
      </form>

      <style>{`
        @keyframes rtm-fade { from { opacity: 0 } to { opacity: 1 } }
        @keyframes rtm-pop {
          from { opacity: 0; transform: translateY(8px) scale(.97) }
          to   { opacity: 1; transform: translateY(0)    scale(1) }
        }
      `}</style>
    </div>
  );
}
