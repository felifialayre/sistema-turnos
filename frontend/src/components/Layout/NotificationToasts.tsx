import { useEffect } from "react";

import type { NotificationToast } from "./useNotificationsWatcher";

const AUTO_DISMISS_MS = 5000;

interface NotificationToastsProps {
  toasts: NotificationToast[];
  onDismiss: (id: string) => void;
}

export default function NotificationToasts({ toasts, onDismiss }: NotificationToastsProps) {
  if (toasts.length === 0) return null;

  return (
    <div
      style={{
        position: "fixed",
        top: 24,
        right: 24,
        zIndex: 9999,
        display: "flex",
        flexDirection: "column",
        gap: 12,
      }}
    >
      {toasts.map((toast) => (
        <ToastCard key={toast.id} toast={toast} onDismiss={onDismiss} />
      ))}
    </div>
  );
}

function ToastCard({ toast, onDismiss }: { toast: NotificationToast; onDismiss: (id: string) => void }) {
  useEffect(() => {
    const timer = setTimeout(() => onDismiss(toast.id), AUTO_DISMISS_MS);
    return () => clearTimeout(timer);
  }, [toast.id, onDismiss]);

  return (
    <div
      style={{
        background: "#fff",
        borderRadius: 12,
        boxShadow: "0 4px 24px rgba(0,0,0,.15)",
        padding: "16px 20px",
        minWidth: 300,
        maxWidth: 380,
        display: "flex",
        alignItems: "flex-start",
        gap: 12,
        borderLeft: "4px solid var(--teal-400)",
      }}
    >
      <div
        style={{
          width: 36,
          height: 36,
          borderRadius: "50%",
          background: "rgba(20,184,166,.12)",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          flexShrink: 0,
          fontSize: 18,
        }}
      >
        🔔
      </div>
      <div style={{ flexGrow: 1 }}>
        <div style={{ fontSize: 14, fontWeight: 600, color: "var(--navy-900)" }}>
          {toast.title || "Nueva notificación"}
        </div>
        <div style={{ fontSize: 13, color: "var(--gray-400)", marginTop: 2 }}>{toast.body}</div>
      </div>
      <button
        onClick={() => onDismiss(toast.id)}
        aria-label="Cerrar"
        style={{
          background: "none",
          border: "none",
          cursor: "pointer",
          color: "var(--gray-400)",
          fontSize: 20,
          lineHeight: 1,
          padding: 0,
        }}
      >
        ×
      </button>
    </div>
  );
}
