import type { BlockedDayDetail } from "@/services/appointmentsApi";

import { TODAY, formatDayHeader, isToday, toDateString } from "./utils/date";

interface Props {
  date: Date;
  blockedDays: Set<string>;
  blockedDetailsByDate: Record<string, BlockedDayDetail[]>;
  openBlockedInfo: string | null;
  setOpenBlockedInfo: (v: string | null | ((cur: string | null) => string | null)) => void;
  onOpenBlockDay: (dayStr: string) => void;
  onSelectDay?: (date: Date) => void;
}

export function DayHeaderCell({
  date,
  blockedDays,
  blockedDetailsByDate,
  openBlockedInfo,
  setOpenBlockedInfo,
  onOpenBlockDay,
  onSelectDay,
}: Props) {
  const { dow, num } = formatDayHeader(date);
  const today = isToday(date);
  const dayStr = toDateString(date);
  const isBlocked = blockedDays.has(dayStr);
  const isFutureOrToday = date >= TODAY;
  const partialBlocks = (blockedDetailsByDate[dayStr] ?? []).filter((b) => b.employeeId != null);
  const hasPartialBlocks = !isBlocked && partialBlocks.length > 0;

  return (
    <div
      style={{
        textAlign: "center",
        padding: "8px 0",
        position: "relative",
        background: isBlocked
          ? "repeating-linear-gradient(135deg, transparent, transparent 4px, rgba(220,53,69,.07) 4px, rgba(220,53,69,.07) 8px)"
          : undefined,
        borderRadius: 4,
      }}
    >
      <div
        style={{
          fontSize: 11,
          fontWeight: 500,
          color: isBlocked ? "#dc3545" : "var(--gray-400)",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          gap: 3,
        }}
      >
        {dow}
      </div>
      <div
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          gap: 4,
          margin: "2px auto 0",
        }}
      >
        <div
          onClick={() => onSelectDay?.(date)}
          style={{
            fontSize: 18,
            fontWeight: 700,
            color: today ? "#fff" : "var(--navy-900)",
            background: today ? "var(--teal-500, #14b8a6)" : "transparent",
            borderRadius: "50%",
            width: 32,
            height: 32,
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            cursor: onSelectDay ? "pointer" : "default",
            transition: "background .15s",
          }}
          onMouseEnter={(e) => { if (onSelectDay && !today) (e.currentTarget as HTMLDivElement).style.background = "var(--teal-light, #e6f5f1)"; }}
          onMouseLeave={(e) => { if (!today) (e.currentTarget as HTMLDivElement).style.background = "transparent"; }}
        >
          {num}
        </div>
        {hasPartialBlocks && (
          <div style={{ position: "relative" }}>
            <button
              type="button"
              title={`${partialBlocks.length} empleado${partialBlocks.length > 1 ? "s" : ""} bloqueado${partialBlocks.length > 1 ? "s" : ""} este día`}
              onClick={(e) => {
                e.stopPropagation();
                setOpenBlockedInfo((cur) => (cur === dayStr ? null : dayStr));
              }}
              style={{
                background: "none",
                border: "none",
                cursor: "pointer",
                padding: 0,
                fontSize: 14,
                lineHeight: 1,
                color: "#f59e0b",
              }}
              aria-label="Ver empleados bloqueados"
            >
              ⚠️
            </button>
            {openBlockedInfo === dayStr && (
              <div
                onClick={(e) => e.stopPropagation()}
                style={{
                  position: "absolute",
                  top: "calc(100% + 6px)",
                  left: "50%",
                  transform: "translateX(-50%)",
                  background: "#fff",
                  border: "1px solid #e5e7eb",
                  borderRadius: 6,
                  boxShadow: "0 4px 12px rgba(0,0,0,.1)",
                  padding: "8px 10px",
                  zIndex: 30,
                  minWidth: 160,
                  textAlign: "left",
                }}
              >
                <div style={{ fontSize: 11, fontWeight: 600, color: "var(--gray-600)", marginBottom: 4 }}>
                  Empleados bloqueados
                </div>
                <ul style={{ listStyle: "none", padding: 0, margin: 0, fontSize: 12 }}>
                  {partialBlocks.map((b) => (
                    <li key={b.employeeId} style={{ display: "flex", alignItems: "center", gap: 4, padding: "2px 0" }}>
                      <span>🔒</span>
                      <span>{b.employeeName}</span>
                    </li>
                  ))}
                </ul>
              </div>
            )}
          </div>
        )}
      </div>
      {isFutureOrToday && !isBlocked && (
        <button
          title="Bloquear este día"
          onClick={() => onOpenBlockDay(dayStr)}
          onMouseEnter={(e) => {
            e.currentTarget.style.background = "#f1f3f5";
            e.currentTarget.style.borderColor = "#adb5bd";
          }}
          onMouseLeave={(e) => {
            e.currentTarget.style.background = "#fff";
            e.currentTarget.style.borderColor = "#dee2e6";
          }}
          style={{
            position: "absolute",
            top: 4,
            right: 4,
            background: "#fff",
            border: "1px solid #dee2e6",
            borderRadius: 4,
            cursor: "pointer",
            fontSize: 11,
            padding: "1px 5px",
            lineHeight: 1.2,
            transition: "background-color .15s, border-color .15s",
          }}
        >
          🚫
        </button>
      )}
      {isFutureOrToday && isBlocked && (
        <button
          title="Desbloquear día"
          onClick={() => onOpenBlockDay(dayStr)}
          onMouseEnter={(e) => {
            e.currentTarget.style.background = "#dc3545";
            e.currentTarget.style.color = "#fff";
          }}
          onMouseLeave={(e) => {
            e.currentTarget.style.background = "#fff";
            e.currentTarget.style.color = "#dc3545";
          }}
          style={{
            position: "absolute",
            top: 4,
            right: 4,
            background: "#fff",
            border: "1px solid #dc3545",
            color: "#dc3545",
            borderRadius: 4,
            cursor: "pointer",
            fontSize: 10,
            padding: "2px 6px",
            lineHeight: 1.2,
            fontWeight: 600,
            whiteSpace: "nowrap",
            transition: "background-color .15s, color .15s",
          }}
        >
          Desbloquear
        </button>
      )}
    </div>
  );
}
