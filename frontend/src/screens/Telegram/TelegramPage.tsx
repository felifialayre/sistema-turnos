import { useState } from "react";
import { Alert } from "react-bootstrap";

import { useAuth } from "@/models/auth/AuthContext";
import { api } from "@/services/apiClient";

function copyToClipboard(text: string, onCopied: () => void) {
  navigator.clipboard
    .writeText(text)
    .then(onCopied)
    .catch(() => onCopied());
}

export default function TelegramPage() {
  const { user, updateUser } = useAuth();

  const isLinked = Boolean(user?.telegramBotLink);
  const [token, setToken] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);

  const handleLink = async () => {
    if (token.trim().length < 10) return;
    setLoading(true);
    setError(null);
    try {
      await api.post("/user/telegram-token", { token: token.trim() });
      const updated = await api.get<{ telegramBotLink: string }>("/user/me");
      updateUser?.({ telegramBotLink: updated.telegramBotLink });
      setToken("");
    } catch {
      setError("No se pudo vincular el bot. Verificá el token e intentá de nuevo.");
    } finally {
      setLoading(false);
    }
  };

  const handleCopy = () => {
    copyToClipboard(user?.telegramBotLink ?? "", () => {
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    });
  };

  return (
    <div className="container-fluid p-0">
      <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
        Integración Telegram
      </h1>
      <p style={{ color: "var(--gray-400)", fontSize: 14 }} className="mb-4">
        Conectá tu bot de Telegram para recibir notificaciones de turnos y permitir que tus clientes reserven directamente desde la app.
      </p>

      <div className="card-soft p-3 p-md-4" style={{ maxWidth: 640 }}>
        {error && (
          <Alert variant="danger" className="py-2 mb-3" style={{ fontSize: 13 }}>
            {error}
          </Alert>
        )}

        {isLinked ? (
          /* Bot linked status */
          <>
            <Alert variant="success" className="py-2 mb-3" style={{ fontSize: 13 }}>
              Bot vinculado correctamente. Tus clientes ya pueden escribirte.
            </Alert>

            <p style={{ fontSize: 14, color: "var(--gray-600)", marginBottom: 8 }}>
              Compartí este enlace con tus clientes:
            </p>

            {/* Link box */}
            <div
              style={{
                display: "flex",
                alignItems: "center",
                background: "var(--gray-50, #f4f6f9)",
                border: "1px solid var(--gray-100, #e4e7ef)",
                borderRadius: 8,
                overflow: "hidden",
                marginBottom: 14,
              }}
            >
              <input
                type="text"
                readOnly
                value={user?.telegramBotLink ?? ""}
                style={{
                  flex: 1,
                  border: "none",
                  background: "transparent",
                  padding: "9px 12px",
                  fontSize: 13,
                  color: "var(--gray-600)",
                  outline: "none",
                  minWidth: 0,
                }}
              />
              <button
                onClick={handleCopy}
                style={{
                  background: "none",
                  border: "none",
                  borderLeft: "1px solid var(--gray-100, #e4e7ef)",
                  padding: "9px 14px",
                  cursor: "pointer",
                  fontSize: 12,
                  fontWeight: 600,
                  color: "var(--teal-600, #14b8a6)",
                  whiteSpace: "nowrap",
                }}
              >
                {copied ? "✓ Copiado" : "Copiar"}
              </button>
            </div>

            <div className="d-flex align-items-center gap-3 flex-wrap">
              <a
                href={user?.telegramBotLink}
                target="_blank"
                rel="noreferrer"
                style={{ fontSize: 13, color: "var(--teal-600, #14b8a6)", textDecoration: "none" }}
              >
                Probar mi bot →
              </a>
            </div>
          </>
        ) : (
          /* Bot not linked status */
          <>
            <p style={{ fontSize: 14, color: "var(--gray-600)" }} className="mb-3">
              Pegá el token de tu bot de Telegram (lo conseguís hablando con <strong>@BotFather</strong> en Telegram).
            </p>

            {/* Quick steps */}
            <ol
              style={{
                fontSize: 13,
                color: "var(--gray-600)",
                paddingLeft: 18,
                marginBottom: 20,
                lineHeight: 1.8,
              }}
            >
              <li>
                Abrí Telegram y buscá <strong>@BotFather</strong>
              </li>
              <li>
                Mandá el comando{" "}
                <code style={{ background: "var(--gray-50)", padding: "1px 5px", borderRadius: 4 }}>/newbot</code>
              </li>
              <li>Seguí los pasos y copiá el token que te da</li>
              <li>
                Pegalo acá abajo y hacé clic en <strong>Vincular bot</strong>
              </li>
            </ol>

            <div className="mb-3">
              <label className="form-label" style={{ fontSize: 12, fontWeight: 600 }}>
                Token del bot
              </label>
              <input
                className="form-control"
                placeholder="123456:ABC-DEF1234ghIkl-zyx57W2v1u123ew11"
                value={token}
                onChange={(event) => setToken(event.target.value)}
                disabled={loading}
              />
            </div>

            <button className="btn-teal" disabled={token.trim().length < 10 || loading} onClick={handleLink}>
              {loading ? "Vinculando…" : "Vincular bot"}
            </button>
          </>
        )}
      </div>
    </div>
  );
}
