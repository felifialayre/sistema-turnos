import { useEffect } from "react";

interface ActionErrorModalProps {
  open: boolean;
  title?: string;
  message: string | null;
  onClose: () => void;
}

export default function ActionErrorModal({
  open,
  title = "No se pudo completar la acción",
  message,
  onClose,
}: ActionErrorModalProps) {
  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKey);
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      window.removeEventListener("keydown", onKey);
      document.body.style.overflow = prevOverflow;
    };
  }, [open, onClose]);

  if (!open) return null;

  return (
    <div
      role="alertdialog"
      aria-modal="true"
      aria-labelledby="action-error-title"
      onClick={onClose}
      style={{
        position: "fixed",
        inset: 0,
        background: "rgba(15, 23, 42, .55)",
        backdropFilter: "blur(4px)",
        WebkitBackdropFilter: "blur(4px)",
        zIndex: 10001,
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        padding: 16,
      }}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        style={{
          background: "#fff",
          borderRadius: 16,
          width: "100%",
          maxWidth: 440,
          boxShadow: "0 24px 60px rgba(2, 6, 23, .25)",
          overflow: "hidden",
        }}
      >
        <div
          style={{
            display: "flex",
            alignItems: "flex-start",
            gap: 14,
            padding: "20px 22px 8px",
          }}
        >
          <div
            aria-hidden
            style={{
              width: 44,
              height: 44,
              borderRadius: 12,
              background: "rgba(220, 38, 38, .10)",
              color: "#dc2626",
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              flexShrink: 0,
              fontSize: 22,
              lineHeight: 1,
            }}
          >
            ⚠
          </div>
          <div style={{ flexGrow: 1 }}>
            <h2
              id="action-error-title"
              style={{
                margin: 0,
                fontSize: 18,
                fontWeight: 600,
                color: "var(--navy-900, #0f172a)",
                letterSpacing: "-.2px",
              }}
            >
              {title}
            </h2>
            <p
              style={{
                margin: "6px 0 0",
                fontSize: 14,
                color: "var(--gray-600, #475569)",
                lineHeight: 1.5,
              }}
            >
              {message ?? "Ocurrió un error inesperado. Intentá nuevamente."}
            </p>
          </div>
        </div>

        <div
          style={{
            display: "flex",
            justifyContent: "flex-end",
            padding: "8px 22px 20px",
          }}
        >
          <button
            type="button"
            onClick={onClose}
            style={{
              padding: "9px 18px",
              borderRadius: 10,
              border: "none",
              background: "linear-gradient(180deg, #ef4444, #dc2626)",
              color: "#fff",
              fontSize: 14,
              fontWeight: 600,
              cursor: "pointer",
              boxShadow: "0 6px 14px rgba(220,38,38,.25)",
              minWidth: 100,
            }}
          >
            Entendido
          </button>
        </div>
      </div>
    </div>
  );
}
