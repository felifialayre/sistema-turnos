import { useEffect, useRef, useState } from "react";

interface Props {
  options: { value: string; label: string }[];
  value: string;
  onChange: (v: string) => void;
  disabled?: boolean;
}

export function EmployeePicker({ options, value, onChange, disabled }: Props) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);
  const selected = options.find((o) => o.value === value);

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
        style={{
          cursor: disabled ? "not-allowed" : "pointer",
          userSelect: "none",
          opacity: disabled ? 0.6 : 1,
          background: disabled ? "#f8f9fa" : "#fff",
        }}
        onClick={() => {
          if (!disabled) setOpen((o) => !o);
        }}
      >
        <span style={{ color: selected && selected.value !== "" ? "var(--navy-900)" : "var(--gray-400)" }}>
          {selected ? selected.label : "Seleccioná un servicio"}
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
          {options.map((o) => {
            const isSel = o.value === value;
            return (
              <div
                key={o.value}
                onClick={() => {
                  onChange(o.value);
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
                {o.label}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
