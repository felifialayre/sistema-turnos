import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

export type PaymentMethod = "mp" | "transfer";
export type PaymentMethodId = PaymentMethod;

interface PaymentMethodListProps {
  selected?: PaymentMethod;
  onSelect?: (m: PaymentMethod) => void;
  value?: PaymentMethod;
  onChange?: (m: PaymentMethod) => void;
}

export default function PaymentMethodList({
  selected,
  onSelect,
  value,
  onChange,
}: PaymentMethodListProps) {
  const provider = readPublicBookingProvider();
  const transferAlias = provider?.transferAlias ?? null;

  const current = value ?? selected ?? "mp";
  const handleSelect = (m: PaymentMethod) => {
    onSelect?.(m);
    onChange?.(m);
  };
  const isMp = current === "mp";
  const isTr = current === "transfer";

  return (
    <>
      {/* Mercado Pago */}
      <div
        onClick={() => handleSelect("mp")}
        style={{
          display: "flex",
          alignItems: "flex-start",
          gap: 14,
          padding: 16,
          border: `1.5px solid ${isMp ? "var(--pt-mp-blue)" : "var(--pt-gray-200)"}`,
          background: isMp ? "#f0f9ff" : "white",
          borderRadius: "var(--pt-radius-sm)",
          cursor: "pointer",
          marginBottom: 10,
        }}
      >
        <input
          type="radio"
          name="method"
          checked={isMp}
          readOnly
          style={{ accentColor: "var(--pt-mp-blue)", marginTop: 2 }}
        />
        <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
          <div
            style={{
              background: "var(--pt-mp-blue)",
              color: "white",
              fontSize: 12,
              fontWeight: 700,
              padding: "4px 10px",
              borderRadius: 6,
              whiteSpace: "nowrap",
            }}
          >
            Mercado Pago
          </div>
          <div>
            <div style={{ fontWeight: 600, fontSize: 14 }}>Mercado Pago</div>
            <div className="pt-text-muted" style={{ fontSize: 13 }}>
              Tarjeta de crédito/débito, dinero en cuenta, cuotas
            </div>
          </div>
        </div>
      </div>

      {/* Transferencia — only rendered when provider has an alias configured */}
      {transferAlias && (
        <div
          onClick={() => handleSelect("transfer")}
          style={{
            display: "flex",
            alignItems: "flex-start",
            gap: 14,
            padding: 16,
            border: `1.5px solid ${isTr ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
            background: isTr ? "var(--pt-teal-light)" : "white",
            borderRadius: "var(--pt-radius-sm)",
            cursor: "pointer",
            marginBottom: 10,
          }}
        >
          <input
            type="radio"
            name="method"
            checked={isTr}
            readOnly
            style={{ accentColor: "var(--pt-teal)", marginTop: 2 }}
          />
          <div>
            <div style={{ fontWeight: 600, fontSize: 14 }}>
              Transferencia bancaria
            </div>
            <div className="pt-text-muted" style={{ fontSize: 13 }}>
              Alias: <code>{transferAlias}</code> · Una vez acreditada,
              confirmamos tu turno
            </div>
          </div>
        </div>
      )}
    </>
  );
}
