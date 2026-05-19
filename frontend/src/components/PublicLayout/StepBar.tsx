interface StepBarProps {
  total: number;
  current: number;
}

export default function StepBar({ total, current }: StepBarProps) {
  return (
    <div className="pt-step-bar">
      {Array.from({ length: total }).map((_, i) => {
        const cls = i < current - 1 ? "done" : i === current - 1 ? "active" : "";
        return <div key={i} className={`pt-step ${cls}`} />;
      })}
    </div>
  );
}
