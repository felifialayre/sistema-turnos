import { Link } from "react-router-dom";

interface WizardHeaderProps {
  backTo?: string;
  breadcrumb: string;
  title: string;
}

export default function WizardHeader({ backTo, breadcrumb, title }: WizardHeaderProps) {
  return (
    <div style={{ marginBottom: 28, display: "flex", alignItems: "center", gap: 12 }}>
      {backTo && (
        <Link to={backTo} className="pt-btn pt-btn-ghost pt-btn-sm">← Atrás</Link>
      )}
      <div>
        <div style={{ fontSize: 13, color: "var(--pt-gray-400)" }}>{breadcrumb}</div>
        <h1 style={{ fontSize: 24, fontWeight: 700, color: "var(--pt-navy)" }}>{title}</h1>
      </div>
    </div>
  );
}
