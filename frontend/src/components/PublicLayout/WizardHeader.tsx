import { Link } from "react-router-dom";

interface WizardHeaderProps {
  backTo?: string;
  breadcrumb?: string;
  title: string;
  subtitle?: string;
}

export default function WizardHeader({ backTo, breadcrumb, title, subtitle }: WizardHeaderProps) {
  return (
    <div className="d-flex align-items-start gap-2 mb-4" style={{ minWidth: 0 }}>
      {backTo && (
        <Link to={backTo} className="pt-btn pt-btn-ghost pt-btn-sm flex-shrink-0 mt-1">← Atrás</Link>
      )}
      <div style={{ minWidth: 0 }}>
        {breadcrumb && <div style={{ fontSize: 13, color: "var(--pt-gray-400)" }}>{breadcrumb}</div>}
        <h1 className="mb-0" style={{ fontSize: "clamp(20px, 5vw, 28px)", fontWeight: 700, color: "var(--pt-navy)", wordBreak: "break-word" }}>{title}</h1>
        {subtitle && <div style={{ fontSize: 14, color: "var(--pt-gray-500)", marginTop: 4 }}>{subtitle}</div>}
      </div>
    </div>
  );
}
