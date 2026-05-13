import { useEffect, useRef, useState } from "react";

interface Props {
  slots: string[];
  value: string;
  onChange: (v: string) => void;
}

export function SlotPicker({ slots, value, onChange }: Props) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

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
        className="form-control d-flex justify-content-between align-items-center"
        style={{ cursor: "pointer", userSelect: "none" }}
        onClick={() => setOpen((o) => !o)}
      >
        <span>{value || "Seleccioná un horario"}</span>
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
          {slots.map((s) => (
            <div
              key={s}
              onClick={() => {
                onChange(s);
                setOpen(false);
              }}
              style={{
                padding: "10px 14px",
                cursor: "pointer",
                fontSize: 14,
                background: s === value ? "var(--teal-50, #f0fdfa)" : "#fff",
                color: s === value ? "var(--teal-600)" : "var(--navy-900)",
                fontWeight: s === value ? 600 : 400,
              }}
              onMouseEnter={(e) => {
                if (s !== value) (e.currentTarget as HTMLDivElement).style.background = "#f8f9fa";
              }}
              onMouseLeave={(e) => {
                if (s !== value) (e.currentTarget as HTMLDivElement).style.background = "#fff";
              }}
            >
              {s}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
