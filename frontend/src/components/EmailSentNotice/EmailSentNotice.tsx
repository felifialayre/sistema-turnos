import { Link } from "react-router-dom";

type EmailSentNoticeProps = {
  /** Email al que se envió el link de confirmación. */
  email: string;
  /** Ruta del "Iniciá sesión" (incluyendo query string si hace falta). */
  loginTo: string;
};

/**
 * Aviso de "Revisá tu email" tras un registro exitoso.
 * Template compartido por el registro de prestador y el de cliente.
 */
export default function EmailSentNotice({ email, loginTo }: EmailSentNoticeProps) {
  return (
    <div className="w-100 text-center" style={{ maxWidth: 420 }}>
      <div style={{ fontSize: 56, marginBottom: 16 }}>📬</div>
      <h2 style={{ fontSize: 24, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-2">
        Revisá tu email
      </h2>
      <p style={{ fontSize: 14, color: "var(--gray-400)", lineHeight: 1.6 }} className="mb-4">
        Te enviamos un mail a <strong>{email}</strong> con un link para confirmar tu cuenta. Hacé clic en el botón del
        mail para activarla.
      </p>
      <p style={{ fontSize: 13, color: "var(--gray-400)" }}>
        ¿Ya confirmaste?{" "}
        <Link to={loginTo} style={{ color: "var(--teal-400)", textDecoration: "none", fontWeight: 500 }}>
          Iniciá sesión
        </Link>
      </p>
    </div>
  );
}
