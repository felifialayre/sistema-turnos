import { Alert } from "react-bootstrap";

import type { UseTelegramPageReturn } from "./hooks/useTelegramPage";

export default function TelegramView({
  user,
  isLinked,
  token,
  setToken,
  loading,
  error,
  copied,
  handleLink,
  handleCopy,
}: UseTelegramPageReturn) {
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
          <>
            <Alert variant="success" className="py-2 mb-3" style={{ fontSize: 13 }}>
              Bot vinculado correctamente. Tus clientes ya pueden escribirte.
            </Alert>

            <p style={{ fontSize: 14, color: "var(--gray-600)", marginBottom: 8 }}>
              Compartí este enlace con tus clientes:
            </p>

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
          <>
            <p style={{ fontSize: 14, color: "var(--gray-600)" }} className="mb-3">
              Pegá el token de tu bot de Telegram (lo conseguís hablando con <strong>@BotFather</strong> en Telegram).
            </p>

            <ol
              style={{
                fontSize: 13,
                color: "var(--gray-600)",
                paddingLeft: 18,
                marginBottom: 20,
                lineHeight: 1.8,
              }}
            >
              <li>Abrí Telegram y buscá <strong>@BotFather</strong></li>
              <li>
                Mandá el comando{" "}
                <code style={{ background: "var(--gray-50)", padding: "1px 5px", borderRadius: 4 }}>/newbot</code>
              </li>
              <li>Seguí los pasos y copiá el token que te da</li>
              <li>Pegalo acá abajo y hacé clic en <strong>Vincular bot</strong></li>
            </ol>

            <div className="mb-3">
              <label className="form-label" style={{ fontSize: 12, fontWeight: 600 }}>
                Token del bot
              </label>
              <input
                className="form-control"
                placeholder="123456:ABC-DEF1234ghIkl-zyx57W2v1u123ew11"
                value={token}
                onChange={(e) => setToken(e.target.value)}
                disabled={loading}
              />
            </div>

            <button
              className="btn-teal"
              disabled={token.trim().length < 10 || loading}
              onClick={() => void handleLink()}
            >
              {loading ? "Vinculando…" : "Vincular bot"}
            </button>
          </>
        )}
      </div>
    </div>
  );
}
