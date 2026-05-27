export interface BookingSelection {
  serviceName?: string;
  servicePrice?: string;
  employeeName?: string;
  dateLabel?: string;
  timeLabel?: string;
}

interface BookingSelectionSidebarProps {
  selection: BookingSelection;
  footerHint?: string;
}

const row = (label: string, value: string, tone: "success" | "teal") => (
  <div
    style={{
      background: tone === "success" ? "var(--pt-success-light)" : "var(--pt-teal-light)",
      borderRadius: "var(--pt-radius-sm)",
      padding: "12px 14px",
    }}
  >
    <div
      style={{
        fontSize: 11,
        fontWeight: 600,
        color: tone === "success" ? "var(--pt-success)" : "var(--pt-teal)",
        textTransform: "uppercase",
        letterSpacing: ".5px",
        marginBottom: 3,
      }}
    >
      {label}
    </div>
    <div style={{ fontWeight: 600 }}>{value}</div>
  </div>
);

export default function BookingSelectionSidebar({ selection, footerHint }: BookingSelectionSidebarProps) {
  return (
    <div className="pt-sidebar">
      <div style={{ fontSize: 15, fontWeight: 600, marginBottom: 16, color: "var(--pt-navy)" }}>
        Tu selección
      </div>
      <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
        {selection.serviceName &&
          row("✓ Servicio", `${selection.serviceName}${selection.servicePrice ? ` · ${selection.servicePrice}` : ""}`, "success")}
        {selection.employeeName && row("Profesional", selection.employeeName, selection.dateLabel ? "success" : "teal")}
        {selection.dateLabel && selection.timeLabel &&
          row("Fecha y hora", `${selection.dateLabel} · ${selection.timeLabel}`, "teal")}
      </div>
      {footerHint && (
        <div style={{ marginTop: 16, fontSize: 13, color: "var(--pt-gray-500)" }}>{footerHint}</div>
      )}
    </div>
  );
}
