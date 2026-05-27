import { type PublicService } from "../publicMockData";

interface ServiceCardProps {
  service: PublicService;
}

export default function ServiceCard({ service }: ServiceCardProps) {
  return (
    <div
      style={{
        padding: "18px 20px",
        border: "1.5px solid var(--pt-gray-200)",
        borderRadius: "var(--pt-radius)",
        display: "flex",
        alignItems: "center",
        justifyContent: "space-between",
        background: "white",
        cursor: "pointer",
      }}
    >
      <div>
        <div style={{ fontWeight: 600, fontSize: 15 }}>{service.name}</div>
        <div className="pt-text-muted" style={{ marginTop: 3 }}>
          {service.durationMin} min{service.staffLabel ? ` · ${service.staffLabel}` : ""}
        </div>
      </div>
      <div style={{ textAlign: "right" }}>
        <div style={{ fontSize: 16, fontWeight: 700, color: "var(--pt-teal-dark)" }}>{service.price}</div>
        {service.depositLabel && <div className="pt-badge pt-badge-teal" style={{ marginTop: 4 }}>{service.depositLabel}</div>}
      </div>
    </div>
  );
}
