import { useEffect, useRef, useState } from "react";

interface Props {
  services: { id: string; name: string; durationMinutes: number }[];
  value: string;
  onChange: (v: string) => void;
  isInvalid: boolean;
}

export function ServicePicker({ services, value, onChange, isInvalid }: Props) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);
  const selected = services.find((s) => String(s.id) === value);

  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", handler);
    return () => document.removeEventListener("mousedown", handler);
  }, []);

  return (
    <div ref={ref} style={{ position: "relative" }}>
      <div
        className={`form-control d-flex justify-content-between align-items-center ${isInvalid ? "is-invalid" : ""}`}
        style={{ cursor: "pointer", userSelect: "none" }}
        onClick={() => setOpen((o) => !o)}
      >
        <span style={{ color: selected ? "var(--navy-900)" : "var(--gray-400)" }}>
          {selected ? `${selected.name} (${selected.durationMinutes} min)` : "Seleccioná un servicio"}
        </span>
        <span style={{ fontSize: 10, color: "var(--gray-400)" }}>▼</span>
      </div>
      {open && (
        <div
          style={{
            position: "absolute",
            top: "calc(100% + 4px)",
            left: 0,
            right: 0,
            background: "#fff",
            border: "1px solid var(--gray-200)",
            borderRadius: 8,
            zIndex: 2000,
            maxHeight: 5 * 40,
            overflowY: "auto",
            boxShadow: "0 4px 12px rgba(0,0,0,.1)",
          }}
        >
          {services.map((s) => {
            const isSel = String(s.id) === value;
            return (
              <div
                key={s.id}
                onClick={() => {
                  onChange(String(s.id));
                  setOpen(false);
                }}
                style={{
                  padding: "10px 14px",
                  cursor: "pointer",
                  fontSize: 14,
                  background: isSel ? "var(--teal-50, #f0fdfa)" : "#fff",
                  color: isSel ? "var(--teal-600)" : "var(--navy-900)",
                  fontWeight: isSel ? 600 : 400,
                }}
                onMouseEnter={(e) => {
                  if (!isSel) (e.currentTarget as HTMLDivElement).style.background = "#f8f9fa";
                }}
                onMouseLeave={(e) => {
                  if (!isSel) (e.currentTarget as HTMLDivElement).style.background = "#fff";
                }}
              >
                {s.name} ({s.durationMinutes} min)
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
