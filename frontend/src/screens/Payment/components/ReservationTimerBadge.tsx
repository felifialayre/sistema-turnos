interface ReservationTimerBadgeProps {
  remaining: string;
}

export default function ReservationTimerBadge({ remaining }: ReservationTimerBadgeProps) {
  return (
    <span className="pt-badge pt-badge-warning" style={{ fontSize: 14, padding: "8px 16px" }}>
      ⏱ Tu turno está reservado por <strong style={{ marginLeft: 4 }}>{remaining}</strong>
    </span>
  );
}
