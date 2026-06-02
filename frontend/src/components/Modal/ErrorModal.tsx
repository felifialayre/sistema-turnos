interface ErrorModalProps {
  isOpen: boolean;
  title: string;
  message: string;
  onClose: () => void;
}

export default function ErrorModal({ isOpen, title, message, onClose }: ErrorModalProps) {
  if (!isOpen) return null;

  return (
    <div
      style={{
        position: "fixed",
        inset: 0,
        background: "rgba(0, 0, 0, 0.5)",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        zIndex: 9999,
      }}
      onClick={onClose}
    >
      <div
        style={{
          background: "white",
          borderRadius: "var(--pt-radius)",
          padding: 32,
          maxWidth: 420,
          boxShadow: "0 20px 25px -5px rgba(0, 0, 0, 0.1)",
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 12, marginBottom: 16 }}>
          <div
            style={{
              background: "var(--pt-red-light, #fee2e2)",
              width: 40,
              height: 40,
              borderRadius: "50%",
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              fontSize: 20,
            }}
          >
            ⚠️
          </div>
          <h2 style={{ margin: 0, fontSize: 18, fontWeight: 700, color: "var(--pt-navy)" }}>{title}</h2>
        </div>

        <p style={{ margin: "0 0 24px 0", color: "var(--pt-gray-600)", fontSize: 14, lineHeight: 1.6 }}>
          {message}
        </p>

        <button
          onClick={onClose}
          style={{
            width: "100%",
            padding: "10px 16px",
            background: "var(--pt-navy)",
            color: "white",
            border: "none",
            borderRadius: "var(--pt-radius-sm)",
            fontWeight: 600,
            cursor: "pointer",
            fontSize: 14,
          }}
        >
          Entendido
        </button>
      </div>
    </div>
  );
}
