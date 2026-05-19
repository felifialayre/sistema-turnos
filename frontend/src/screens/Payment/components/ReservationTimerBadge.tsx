interface ReservationTimerBadgeProps {
  remaining?: string;
  minutes?: number;
  seconds?: number;
}

export default function ReservationTimerBadge({ remaining, minutes, seconds }: ReservationTimerBadgeProps) {
  const display = remaining ?? `${String(minutes ?? 0).padStart(2, "0")}:${String(seconds ?? 0).padStart(2, "0")}`;
  return (
    <span className="pt-badge pt-badge-warning" style={{ fontSize: 14, padding: "8px 16px" }}>
      ⏱ Tu turno está reservado por <strong style={{ marginLeft: 4 }}>{display}</strong>
    </span>
  );
}
