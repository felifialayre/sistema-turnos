import type { Appointment, BlockedDayDetail, BlockedTimeRange } from "@/services/appointmentsApi";

import { AppointmentBlock } from "./AppointmentBlock";
import { DayHeaderCell } from "./DayHeaderCell";
import { timeToMinutes, toDateString } from "./utils/date";
import { HOUR_HEIGHT, computeLayout } from "./utils/layout";

interface Props {
  weekDays: Date[];
  loading: boolean;
  filteredAppointments: Appointment[];
  blockedDays: Set<string>;
  blockedRangesByDate: Record<string, BlockedTimeRange[]>;
  blockedDetailsByDate: Record<string, BlockedDayDetail[]>;
  employeeColorMap: Map<number | null, number>;
  providerName: string;
  openBlockedInfo: string | null;
  setOpenBlockedInfo: (v: string | null | ((cur: string | null) => string | null)) => void;
  onOpenBlockDay: (dayStr: string) => void;
  onSelectAppointment: (a: Appointment) => void;
  onSelectDay?: (day: Date) => void;
  minHour: number;
  maxHour: number;
}

export function CalendarGrid({
  weekDays,
  loading,
  filteredAppointments,
  blockedDays,
  blockedRangesByDate,
  blockedDetailsByDate,
  employeeColorMap,
  providerName,
  openBlockedInfo,
  setOpenBlockedInfo,
  onOpenBlockDay,
  onSelectAppointment,
  onSelectDay,
  minHour,
  maxHour,
}: Props) {
  const dynamicHours = Array.from({ length: maxHour - minHour + 1 }, (_, i) => i + minHour);
  const gridStartMin = minHour * 60;

  const appointmentsByDay = (dayString: string) => filteredAppointments.filter((appointment) => appointment.date === dayString);

  return (
    <div style={{ overflowX: "auto" }}>
      <div style={{ minWidth: 700 }}>
        <div style={{ display: "grid", gridTemplateColumns: "52px repeat(7, 1fr)", borderBottom: "2px solid #e5e7eb" }}>
          <div />
          {weekDays.map((d, i) => (
            <DayHeaderCell
              key={i}
              date={d}
              blockedDays={blockedDays}
              blockedDetailsByDate={blockedDetailsByDate}
              openBlockedInfo={openBlockedInfo}
              setOpenBlockedInfo={setOpenBlockedInfo}
              onOpenBlockDay={onOpenBlockDay}
              onSelectDay={onSelectDay}
            />
          ))}
        </div>

        {loading ? (
          <div className="text-center p-4" style={{ color: "var(--gray-400)" }}>
            Cargando turnos...
          </div>
        ) : (
          <div style={{ display: "grid", gridTemplateColumns: "52px repeat(7, 1fr)" }}>
            <div>
              {dynamicHours.map((h) => (
                <div
                  key={h}
                  style={{
                    height: HOUR_HEIGHT,
                    display: "flex",
                    alignItems: "flex-start",
                    justifyContent: "flex-end",
                    paddingRight: 8,
                    paddingTop: 2,
                  }}
                >
                  <span style={{ fontSize: 11, color: "var(--gray-400)" }}>{h}:00</span>
                </div>
              ))}
            </div>

            {weekDays.map((d, di) => {
              const dayString = toDateString(d);
              const dayAppointments = appointmentsByDay(dayString);
              const isBlocked = blockedDays.has(dayString);

              const allBlockedRanges = blockedRangesByDate[dayString] ?? [];
              const dayBlocks = blockedDetailsByDate[dayString] ?? [];
              const hasGlobalDayBlock = dayBlocks.some((block) => block.employeeId == null);
              const employeesWithDayBlock = new Set(
                dayBlocks.filter((block) => block.employeeId != null).map((block) => block.employeeId),
              );
              const globalRanges = allBlockedRanges.filter((range) => range.employeeId == null);
              const visibleRanges = hasGlobalDayBlock
                ? []
                : allBlockedRanges.filter((range) => {
                    if (range.employeeId != null && employeesWithDayBlock.has(range.employeeId)) return false;
                    if (range.employeeId == null) return true;
                    const isCoveredByGlobalRange = globalRanges.some(
                      (globalRange) =>
                        timeToMinutes(globalRange.startTime) <= timeToMinutes(range.startTime) &&
                        timeToMinutes(globalRange.endTime) >= timeToMinutes(range.endTime),
                    );
                    return !isCoveredByGlobalRange;
                  });
              const rangeLayout = computeLayout(visibleRanges);
              const appointmentLayout = computeLayout(dayAppointments);

              return (
                <div
                  key={di}
                  style={{
                    borderLeft: "1px solid #e5e7eb",
                    position: "relative",
                    backgroundColor: isBlocked ? "#fafafa" : "transparent",
                  }}
                >
                  {dynamicHours.map((h) => (
                    <div key={h} style={{ height: HOUR_HEIGHT, borderTop: "1px solid #e5e7eb" }} />
                  ))}

                  {isBlocked && (
                    <div
                      style={{
                        position: "absolute",
                        inset: 0,
                        zIndex: 1,
                        pointerEvents: "none",
                        background:
                          "repeating-linear-gradient(135deg, transparent, transparent 10px, rgba(0,0,0,.03) 10px, rgba(0,0,0,.03) 20px)",
                      }}
                    />
                  )}

                  {visibleRanges.map((range) => {
                    const topMin = timeToMinutes("07:00");
                    const startMin = timeToMinutes(range.startTime);
                    const endMin = timeToMinutes(range.endTime);
                    const top = ((startMin - topMin) / 60) * HOUR_HEIGHT;
                    const height = Math.max(((endMin - startMin) / 60) * HOUR_HEIGHT, 16);
                    const label = range.employeeName ?? "Todo el local";
                    const { col, totalCols } = rangeLayout.get(range.id) ?? { col: 0, totalCols: 1 };
                    const colWidth = 100 / totalCols;
                    return (
                      <div
                        key={range.id}
                        title={`Bloqueado ${range.startTime}–${range.endTime}${range.employeeName ? ` · ${range.employeeName}` : " · Todo el local"}${range.reason ? ` · ${range.reason}` : ""}`}
                        style={{
                          position: "absolute",
                          top,
                          height,
                          left: `${col * colWidth}%`,
                          width: `${colWidth}%`,
                          zIndex: 1,
                          background:
                            "repeating-linear-gradient(135deg, rgba(107,114,128,.18), rgba(107,114,128,.18) 6px, rgba(107,114,128,.08) 6px, rgba(107,114,128,.08) 12px)",
                          borderTop: "1px solid rgba(107,114,128,.35)",
                          borderBottom: "1px solid rgba(107,114,128,.35)",
                          borderLeft: col > 0 ? "1px solid rgba(107,114,128,.35)" : undefined,
                          pointerEvents: "none",
                          overflow: "hidden",
                          padding: "2px 6px",
                          display: "flex",
                          alignItems: "flex-start",
                        }}
                      >
                        {height >= 22 && (
                          <span
                            style={{
                              fontSize: 10,
                              lineHeight: 1.2,
                              fontWeight: 600,
                              color: "rgba(55,65,81,.85)",
                              whiteSpace: "nowrap",
                              overflow: "hidden",
                              textOverflow: "ellipsis",
                              display: "block",
                              maxWidth: "100%",
                            }}
                          >
                            {label}
                          </span>
                        )}
                        <span
                          style={{
                            position: "absolute",
                            top: 2,
                            right: 4,
                            fontSize: 10,
                            opacity: 0.6,
                            lineHeight: 1,
                          }}
                        >
                          🔒
                        </span>
                      </div>
                    );
                  })}

                  <div
                    style={{
                      position: "absolute",
                      top: 0,
                      left: 0,
                      right: 0,
                      bottom: 0,
                      zIndex: 2,
                    }}
                  >
                    {dayAppointments.map((appointment) => {
                      const { col, totalCols } = appointmentLayout.get(appointment.id) ?? { col: 0, totalCols: 1 };
                      return (
                        <AppointmentBlock
                          key={appointment.id}
                          appointment={appointment}
                          colorMap={employeeColorMap}
                          col={col}
                          totalCols={totalCols}
                          providerName={providerName}
                          onClick={() => onSelectAppointment(appointment)}
                          gridStartMin={gridStartMin}
                        />
                      );
                    })}
                  </div>

                  {isBlocked && (
                    <div
                      style={{
                        position: "absolute",
                        top: 5,
                        right: 5,
                        zIndex: 3,
                        fontSize: "14px",
                        opacity: 0.6,
                      }}
                    >
                      🔒
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
