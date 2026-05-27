import type { Appointment, BlockedDayDetail } from "@/services/appointmentsApi";

import { addDays, isToday, toDateString } from "./utils/date";
import { BLOCK_COLORS } from "./utils/layout";

interface Props {
  monthStart: Date;
  filteredAppointments: Appointment[];
  blockedDays: Set<string>;
  blockedDetailsByDate: Record<string, BlockedDayDetail[]>;
  employeeColorMap: Map<number | null, number>;
  loading: boolean;
  onSelectDay: (day: Date) => void;
}

function getMonthGrid(monthStart: Date): Date[][] {
  const year = monthStart.getFullYear();
  const month = monthStart.getMonth();
  const firstDay = new Date(year, month, 1);
  const lastDay = new Date(year, month + 1, 0);
  const startDow = firstDay.getDay() === 0 ? 6 : firstDay.getDay() - 1;
  const gridStart = addDays(firstDay, -startDow);

  const weeks: Date[][] = [];
  let current = gridStart;
  while (current <= lastDay || weeks.length < 6) {
    const week: Date[] = [];
    for (let i = 0; i < 7; i++) {
      week.push(new Date(current));
      current = addDays(current, 1);
    }
    weeks.push(week);
    if (weeks.length >= 6) break;
  }
  return weeks;
}

const DOW_LABELS = ["Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"];

export function MonthGrid({
  monthStart,
  filteredAppointments,
  blockedDays,
  employeeColorMap,
  loading,
  onSelectDay,
}: Props) {
  const weeks = getMonthGrid(monthStart);
  const currentMonth = monthStart.getMonth();

  const appointmentsByDay: Record<string, Appointment[]> = {};
  for (const appt of filteredAppointments) {
    (appointmentsByDay[appt.date] ??= []).push(appt);
  }

  const getColor = (employeeId: number | null) => {
    const idx = employeeColorMap.get(employeeId) ?? 0;
    return BLOCK_COLORS[idx % BLOCK_COLORS.length];
  };

  return (
    <div style={{ border: "1px solid #e5e7eb", borderRadius: 8, overflow: "hidden" }}>
      {/* Header days of the week */}
      <div style={{ display: "grid", gridTemplateColumns: "repeat(7, 1fr)", borderBottom: "2px solid #e5e7eb" }}>
        {DOW_LABELS.map((d) => (
          <div
            key={d}
            style={{
              textAlign: "center",
              padding: "6px 0",
              fontSize: 11,
              fontWeight: 600,
              color: "var(--gray-500)",
              textTransform: "uppercase",
              letterSpacing: "0.05em",
            }}
          >
            {d}
          </div>
        ))}
      </div>

      {loading ? (
        <div className="text-center p-5" style={{ color: "var(--gray-400)" }}>
          Cargando turnos...
        </div>
      ) : (
        <div>
          {weeks.map((week, wi) => (
            <div
              key={wi}
              style={{
                display: "grid",
                gridTemplateColumns: "repeat(7, 1fr)",
                borderBottom: wi < weeks.length - 1 ? "1px solid #e5e7eb" : undefined,
              }}
            >
              {week.map((day, di) => {
                const dayStr = toDateString(day);
                const isCurrentMonth = day.getMonth() === currentMonth;
                const isBlocked = blockedDays.has(dayStr);
                const dayAppts = appointmentsByDay[dayStr] ?? [];
                const today = isToday(day);

                return (
                  <div
                    key={di}
                    onClick={() => onSelectDay(day)}
                    style={{
                      minHeight: 90,
                      borderLeft: di > 0 ? "1px solid #e5e7eb" : undefined,
                      padding: "4px 6px",
                      backgroundColor: isBlocked
                        ? "#fafafa"
                        : today
                          ? "var(--teal-50, #f0fdfa)"
                          : "transparent",
                      cursor: "pointer",
                      transition: "background 0.1s",
                      opacity: isCurrentMonth ? 1 : 0.35,
                    }}
                    onMouseEnter={(e) => {
                      if (!isBlocked && !today) (e.currentTarget as HTMLDivElement).style.background = "#f9fafb";
                    }}
                    onMouseLeave={(e) => {
                      if (!isBlocked && !today) (e.currentTarget as HTMLDivElement).style.background = "transparent";
                    }}
                  >
                    {/* Número del día */}
                    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 4 }}>
                      <span
                        style={{
                          fontSize: 12,
                          fontWeight: today ? 700 : 500,
                          color: today ? "var(--teal-600)" : isCurrentMonth ? "var(--gray-700)" : "var(--gray-400)",
                          background: today ? "var(--teal-100, #ccfbf1)" : "transparent",
                          borderRadius: "50%",
                          width: 22,
                          height: 22,
                          display: "flex",
                          alignItems: "center",
                          justifyContent: "center",
                        }}
                      >
                        {day.getDate()}
                      </span>
                      {isBlocked && <span style={{ fontSize: 10, opacity: 0.5 }}>🔒</span>}
                    </div>

                    {/* Chips of appointments */}
                    <div style={{ display: "flex", flexDirection: "column", gap: 2 }}>
                      {dayAppts.slice(0, 3).map((appt) => {
                        const color = getColor(appt.employeeId ?? null);
                        return (
                          <div
                            key={appt.id}
                            title={`${appt.startTime.slice(0, 5)} · ${appt.clientName} · ${appt.serviceName}`}
                            style={{
                              background: color.bg,
                              borderLeft: `3px solid ${color.border}`,
                              color: color.text,
                              fontSize: 10,
                              fontWeight: 500,
                              borderRadius: 3,
                              padding: "1px 5px",
                              whiteSpace: "nowrap",
                              overflow: "hidden",
                              textOverflow: "ellipsis",
                            }}
                          >
                            {appt.startTime.slice(0, 5)} {appt.clientName}
                          </div>
                        );
                      })}
                      {dayAppts.length > 3 && (
                        <div
                          style={{
                            fontSize: 10,
                            color: "var(--gray-400)",
                            fontWeight: 500,
                            paddingLeft: 4,
                          }}
                        >
                          +{dayAppts.length - 3} más
                        </div>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
