import { useState } from "react";
import { Link } from "react-router-dom";
import SplitBranding from "@/components/Branding/SplitBranding";
import { api } from "@/services/apiClient";

export default function ClientForgotPasswordPage() {
  const [email, setEmail] = useState("");
  const [sent, setSent] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const handleSubmit = async () => {
    setError("");
    if (!email.trim()) { setError("Ingresá tu email."); return; }
    setLoading(true);
    try {
      await api.post("/auth/forgot-password", { email }, { auth: false });
    } catch {
      // We always show the same message to avoid revealing whether the email exists
    } finally {
      setSent(true);
      setLoading(false);
    }
  };

  return (
    <div className="container-fluid p-0">
      <div className="row g-0">
        <div className="col-lg-6 d-none d-lg-block">
          <SplitBranding />
        </div>
        <div className="col-12 col-lg-6">
          <div className="split-right">
            <div className="w-100" style={{ maxWidth: 380 }}>
              <h2 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
                ¿Olvidaste tu contraseña?
              </h2>
              {!sent ? (
                <>
                  <p style={{ fontSize: 14, color: "var(--gray-400)" }} className="mb-4">
                    Ingresá el email de tu cuenta y te enviaremos un enlace para restablecerla.
                  </p>
                  <div className="mb-3">
                    <label className="form-label small fw-medium">Email</label>
                    <input
                      type="email"
                      className="form-control"
                      placeholder="tu@email.com"
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      onKeyDown={(e) => e.key === "Enter" && handleSubmit()}
                      autoFocus
                    />
                  </div>
                  {error && <div className="alert alert-danger py-2 small mb-3">{error}</div>}
                  <button className="btn-teal w-100 mb-3" onClick={handleSubmit} disabled={loading}>
                    {loading ? "Enviando..." : "Enviar enlace"}
                  </button>
                  <p className="text-center mb-0">
                    <Link to="/cliente/login" style={{ fontSize: 13, color: "var(--gray-400)", textDecoration: "none" }}>
                      ← Volver al inicio de sesión
                    </Link>
                  </p>
                </>
              ) : (
                <div className="text-center mt-3">
                  <div style={{
                    width: 64, height: 64, background: "#e1f5ee", borderRadius: "50%",
                    display: "flex", alignItems: "center", justifyContent: "center",
                    margin: "0 auto 20px", fontSize: 28,
                  }}>✉️</div>
                  <p style={{ fontSize: 14, color: "var(--gray-400)", lineHeight: 1.7, marginBottom: 16 }}>
                    Si el email <strong style={{ color: "var(--navy-900)" }}>{email}</strong> está registrado,
                    recibirás un enlace en los próximos minutos. Revisá también tu carpeta de spam.
                  </p>
                  <Link to="/cliente/login" className="btn-teal d-inline-block" style={{ fontSize: 14 }}>
                    Volver al inicio de sesión
                  </Link>
                </div>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}