import type { Appointment } from "@/services/appointmentsApi";

import { timeToMinutes } from "./utils/date";
import { HOUR_HEIGHT, getColor } from "./utils/layout";

interface Props {
  appointment: Appointment;
  colorMap: Map<number | null, number>;
  col: number;
  totalCols: number;
  providerName: string;
  onClick: () => void;
  gridStartMin: number;
}

export function AppointmentBlock({ appointment, colorMap, col, totalCols, providerName, onClick, gridStartMin }: Props) {
  const startMin = timeToMinutes(appointment.startTime);
  const endMin = timeToMinutes(appointment.endTime);
  const top = ((startMin - gridStartMin) / 60) * HOUR_HEIGHT;
  const height = Math.max(((endMin - startMin) / 60) * HOUR_HEIGHT, 20);
  const color = getColor(appointment.employeeId, colorMap);
  const colWidth = 100 / totalCols;
  const leftPct = col * colWidth;
  const isShort = height < 34;
  const isTiny = height < 22;

  return (
    <div
      title={`${appointment.clientName}${appointment.clientLastName ? ` ${appointment.clientLastName}` : ""} · ${appointment.serviceName} · ${appointment.startTime.slice(0, 5)} · ${appointment.employeeName ?? providerName}`}
      style={{
        position: "absolute",
        top,
        left: `calc(${leftPct}% + 2px)`,
        width: `calc(${colWidth}% - 4px)`,
        height,
        background: color.bg,
        borderLeft: `3px solid ${color.border}`,
        borderRadius: 6,
        padding: isShort ? "1px 6px" : "2px 6px",
        overflow: "hidden",
        fontSize: isTiny ? 10 : 11,
        lineHeight: 1.15,
        color: color.text,
        zIndex: 2,
        cursor: "pointer",
        display: "flex",
        flexDirection: "column",
        justifyContent: "center",
      }}
      onClick={onClick}
    >
      <div style={{ fontWeight: 600, whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" }}>
        {isShort ? `${appointment.clientName}${appointment.clientLastName ? ` ${appointment.clientLastName}` : ""} · ${appointment.startTime.slice(0, 5)}` : `${appointment.clientName}${appointment.clientLastName ? ` ${appointment.clientLastName}` : ""}`}
      </div>
      {!isShort && (
        <div style={{ opacity: 0.8, whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" }}>
          {appointment.serviceName} · {appointment.startTime.slice(0, 5)} · {appointment.employeeName ?? providerName}
        </div>
      )}
    </div>
  );
}
