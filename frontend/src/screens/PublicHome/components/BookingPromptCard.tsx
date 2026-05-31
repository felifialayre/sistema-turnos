import { Link } from "react-router-dom";
import { useAuth } from "@/models/auth/AuthContext";

interface Props {
  slug: string;
  disabled?: boolean;
}

export default function BookingPromptCard({ slug, disabled = false }: Props) {
  const { user } = useAuth();
  const isClient = !!user && user.role === "USER";

  const reservarTo = isClient
    ? "/reservar/servicio"
    : `/cliente/login?next=/reservar/servicio&slug=${slug}`;

  return (
    <div className="pt-sidebar">
      <div style={{ fontSize: 16, fontWeight: 600, marginBottom: 16 }}>Reservar turno</div>
      <div style={{ fontSize: 14, color: "var(--pt-gray-500)", marginBottom: 20 }}>
        Elegí un servicio y encontrá el horario que más te convenga.
      </div>
      {disabled ? (
        <button
          type="button"
          disabled
          aria-disabled
          className="pt-btn pt-btn-full pt-btn-lg"
          style={{
            background: "var(--pt-gray-200, #e9ecef)",
            color: "var(--pt-gray-500, #6b7280)",
            border: "1px solid var(--pt-gray-200, #e9ecef)",
            cursor: "not-allowed",
          }}
        >
          Reservar ahora
        </button>
      ) : (
        <Link to={reservarTo} className="pt-btn pt-btn-primary pt-btn-full pt-btn-lg">
          Reservar ahora
        </Link>
      )}
      <div style={{ marginTop: 20, paddingTop: 16, borderTop: "1px solid var(--pt-gray-200)" }}>
        <div style={{ fontSize: 12, color: "var(--pt-gray-400)", textAlign: "center" }}>
          Al reservar aceptás los términos de uso de TurnosApp
        </div>
      </div>
    </div>
  );
}
