import { useState } from "react";

import { type PublicService } from "@/screens/PublicHome/publicMockData";

interface ServiceSelectListProps {
  services: PublicService[];
  selectedId: string;
  onSelect: (id: string) => void;
}

export default function ServiceSelectList({ services, selectedId, onSelect }: ServiceSelectListProps) {
  const [query, setQuery] = useState("");
  const filtered = services.filter((s) => s.name.toLowerCase().includes(query.toLowerCase()));

  return (
    <>
      <div style={{ marginBottom: 16 }}>
        <input
          type="text"
          className="pt-form-input"
          placeholder="🔍 Buscar servicio..."
          value={query}
          onChange={(e) => setQuery(e.target.value)}
        />
      </div>
      <div style={{ display: "flex", flexDirection: "column", gap: 10, marginBottom: 28 }}>
        {filtered.map((s) => {
          const selected = s.id === selectedId;
          return (
            <div
              key={s.id}
              onClick={() => onSelect(s.id)}
              style={{
                display: "flex",
                alignItems: "center",
                gap: 12,
                padding: "14px 16px",
                border: `1.5px solid ${selected ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
                borderRadius: "var(--pt-radius)",
                background: selected ? "var(--pt-teal-light)" : "white",
                cursor: "pointer",
              }}
            >
              <div style={{ flex: 1 }}>
                <div style={{ fontWeight: 600, fontSize: 15 }}>{s.name}</div>
                <div className="pt-text-muted" style={{ fontSize: 13, marginTop: 2 }}>
                  {s.durationMin} min{s.staffLabel ? ` · ${s.staffLabel}` : ""}
                </div>
              </div>
              <div style={{ textAlign: "right" }}>
                <div style={{ fontSize: 16, fontWeight: 700, color: "var(--pt-teal-dark)" }}>{s.price}</div>
                {s.depositLabel && <div className="pt-badge pt-badge-teal" style={{ marginTop: 4 }}>{s.depositLabel}</div>}
              </div>
            </div>
          );
        })}
      </div>
    </>
  );
}
