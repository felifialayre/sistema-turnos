import { ALIAS_MAX, DEFAULT_APERTURA, DEFAULT_CIERRE, DIAS, type UseOnboardingPageReturn } from "./hooks/useOnboardingPage";

export default function OnboardingView({
  step,
  setStep,
  saving,
  nombreLocal,
  setNombreLocal,
  nombreError,
  transferAlias,
  aliasError,
  diasAtencion,
  horariosPorDia,
  horarioError,
  handleContinueStep1,
  handleAliasChange,
  handleContinueStep2,
  toggleDia,
  setDaySchedule,
  handleSave,
  handleSkip,
  handleFinish,
}: UseOnboardingPageReturn) {
  return (
    <div
      style={{
        minHeight: "100vh",
        background: "var(--gray-50)",
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        justifyContent: "center",
        padding: "32px 16px",
        fontFamily: "'DM Sans', sans-serif",
      }}
    >
      {/* Logo */}
      <div style={{ display: "flex", alignItems: "center", gap: 10, marginBottom: 40 }}>
        <div
          style={{
            width: 36,
            height: 36,
            background: "#2a9d8f",
            borderRadius: 8,
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            fontSize: 18,
          }}
        >
          📅
        </div>
        <span style={{ fontSize: 18, fontWeight: 700, color: "#1a3a4a" }}>TurnosApp</span>
      </div>

      <div style={{ width: "100%", maxWidth: 520 }}>
        {step < 4 && (
          <div style={{ display: "flex", alignItems: "center", gap: 8, marginBottom: 28, justifyContent: "center" }}>
            {[1, 2, 3].map((s) => (
              <div key={s} style={{ display: "flex", alignItems: "center", gap: 8 }}>
                <div
                  style={{
                    width: 28,
                    height: 28,
                    borderRadius: "50%",
                    background: step >= s ? "#2a9d8f" : "#e2e5e8",
                    color: step >= s ? "white" : "#9ba3ac",
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    fontSize: 13,
                    fontWeight: 600,
                    transition: "all .2s",
                  }}
                >
                  {s}
                </div>
                {s < 3 && (
                  <div
                    style={{
                      width: 40,
                      height: 2,
                      background: step > s ? "#2a9d8f" : "#e2e5e8",
                      transition: "all .2s",
                    }}
                  />
                )}
              </div>
            ))}
          </div>
        )}

        <div
          style={{
            background: "white",
            borderRadius: 16,
            boxShadow: "0 4px 24px rgba(0,0,0,.08), 0 1px 4px rgba(0,0,0,.04)",
            padding: "36px 36px 28px",
          }}
        >
          {step === 1 && (
            <>
              <div style={{ fontSize: 11, fontWeight: 600, color: "#9ba3ac", textTransform: "uppercase", letterSpacing: ".8px", marginBottom: 8 }}>
                Paso 1 de 3
              </div>
              <div style={{ fontSize: 22, fontWeight: 700, color: "#1a3a4a", marginBottom: 8 }}>¡Bienvenido/a! 👋</div>
              <div style={{ fontSize: 14, color: "#5c6470", marginBottom: 28, lineHeight: 1.6 }}>
                Contanos cómo se llama tu local para que tus clientes te encuentren fácilmente.
              </div>
              <div className="mb-4">
                <label style={{ display: "block", fontSize: 12, fontWeight: 600, color: "#5c6470", textTransform: "uppercase", letterSpacing: ".5px", marginBottom: 6 }}>
                  Nombre del local
                </label>
                <input
                  type="text"
                  className="form-control"
                  placeholder="Ej: Peluquería Ana Garcia"
                  value={nombreLocal}
                  onChange={(e) => setNombreLocal(e.target.value)}
                  style={{ fontSize: 15, padding: "10px 14px" }}
                  autoFocus
                />
              </div>
              {nombreError && <div className="alert alert-danger py-2 mb-3" style={{ fontSize: 13 }}>{nombreError}</div>}
              <button
                className="btn btn-primary w-100"
                style={{ background: "#2a9d8f", borderColor: "#2a9d8f", padding: "11px", fontSize: 15, fontWeight: 600 }}
                onClick={() => void handleContinueStep1()}
                disabled={!nombreLocal.trim() || saving}
              >
                {saving ? "Guardando..." : "Continuar →"}
              </button>
              <button className="btn btn-link w-100 mt-2" style={{ color: "#9ba3ac", fontSize: 13 }} onClick={handleSkip}>
                Completar después
              </button>
            </>
          )}

          {step === 2 && (
            <>
              <div style={{ fontSize: 11, fontWeight: 600, color: "#9ba3ac", textTransform: "uppercase", letterSpacing: ".8px", marginBottom: 8 }}>
                Paso 2 de 3
              </div>
              <div style={{ fontSize: 22, fontWeight: 700, color: "#1a3a4a", marginBottom: 8 }}>Alias de transferencia 💸</div>
              <div style={{ fontSize: 14, color: "#5c6470", marginBottom: 28, lineHeight: 1.6 }}>
                Ingresá tu alias bancario para que tus clientes puedan abonarte los turnos. Después vas a poder modificarlo desde <strong>Mi Perfil</strong>.
              </div>
              <div className="mb-2">
                <label style={{ display: "block", fontSize: 12, fontWeight: 600, color: "#5c6470", textTransform: "uppercase", letterSpacing: ".5px", marginBottom: 6 }}>
                  Alias
                </label>
                <input
                  type="text"
                  className="form-control"
                  placeholder="ej: ana.garcia.peluqueria"
                  value={transferAlias}
                  onChange={(e) => handleAliasChange(e.target.value)}
                  maxLength={ALIAS_MAX}
                  style={{ fontSize: 15, padding: "10px 14px" }}
                  autoFocus
                />
                <div style={{ fontSize: 11, color: "#9ba3ac", marginTop: 6, display: "flex", justifyContent: "space-between" }}>
                  <span>Letras, números, punto y guion. Máx {ALIAS_MAX} caracteres.</span>
                  <span>{transferAlias.length}/{ALIAS_MAX}</span>
                </div>
              </div>
              {aliasError && <div className="alert alert-danger py-2 mt-3 mb-3" style={{ fontSize: 13 }}>{aliasError}</div>}
              <div style={{ display: "flex", gap: 10, marginTop: 20, marginBottom: 8 }}>
                <button className="btn btn-outline-secondary" style={{ flex: 1, fontSize: 14 }} onClick={() => setStep(1)} disabled={saving}>
                  ← Atrás
                </button>
                <button
                  className="btn btn-primary"
                  style={{ flex: 2, background: "#2a9d8f", borderColor: "#2a9d8f", fontSize: 14, fontWeight: 600 }}
                  onClick={() => void handleContinueStep2()}
                  disabled={!transferAlias.trim() || saving}
                >
                  {saving ? "Guardando..." : "Continuar →"}
                </button>
              </div>
              <button className="btn btn-link w-100" style={{ color: "#9ba3ac", fontSize: 13 }} onClick={handleSkip}>
                Completar después
              </button>
            </>
          )}

          {step === 3 && (
            <>
              <div style={{ fontSize: 11, fontWeight: 600, color: "#9ba3ac", textTransform: "uppercase", letterSpacing: ".8px", marginBottom: 8 }}>
                Paso 3 de 3
              </div>
              <div style={{ fontSize: 22, fontWeight: 700, color: "#1a3a4a", marginBottom: 8 }}>Horario del local</div>
              <div style={{ fontSize: 14, color: "#5c6470", marginBottom: 24, lineHeight: 1.6 }}>
                Seleccioná los días que atendés y configurá el horario de cada uno.
              </div>

              <div className="mb-3">
                <label style={{ display: "block", fontSize: 12, fontWeight: 600, color: "#5c6470", textTransform: "uppercase", letterSpacing: ".5px", marginBottom: 10 }}>
                  Días de atención
                </label>
                <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
                  {DIAS.map(({ num, label }) => {
                    const selected = diasAtencion.includes(num);
                    return (
                      <button
                        key={num}
                        type="button"
                        onClick={() => toggleDia(num)}
                        style={{
                          padding: "6px 14px",
                          borderRadius: 20,
                          fontSize: 13,
                          fontWeight: selected ? 500 : 400,
                          border: selected ? "1.5px solid #2a9d8f" : "1.5px solid #dee2e6",
                          background: selected ? "#e1f5ee" : "white",
                          color: selected ? "#0f6e56" : "#6c757d",
                          cursor: "pointer",
                          transition: "all .15s",
                        }}
                      >
                        {label}
                      </button>
                    );
                  })}
                </div>
              </div>

              {diasAtencion.length > 0 && (
                <div className="mb-3">
                  <label style={{ display: "block", fontSize: 12, fontWeight: 600, color: "#5c6470", textTransform: "uppercase", letterSpacing: ".5px", marginBottom: 10 }}>
                    Horarios por día
                  </label>
                  <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
                    {diasAtencion.map((num) => {
                      const dia = DIAS.find((d) => d.num === num)!;
                      const h = horariosPorDia[num] ?? { apertura: DEFAULT_APERTURA, cierre: DEFAULT_CIERRE };
                      const invalido = h.cierre <= h.apertura;
                      return (
                        <div
                          key={num}
                          style={{
                            display: "flex",
                            alignItems: "center",
                            gap: 10,
                            background: "#f8f9fa",
                            borderRadius: 8,
                            padding: "8px 12px",
                            border: invalido ? "1px solid #dc3545" : "1px solid #e9ecef",
                          }}
                        >
                          <span style={{ width: 82, fontSize: 13, fontWeight: 500, color: "#1a3a4a", flexShrink: 0 }}>
                            {dia.label}
                          </span>
                          <input
                            type="time"
                            className="form-control form-control-sm"
                            value={h.apertura}
                            onChange={(e) => setDaySchedule(num, "apertura", e.target.value)}
                            style={{ maxWidth: 110 }}
                          />
                          <span style={{ fontSize: 12, color: "#9ba3ac" }}>–</span>
                          <input
                            type="time"
                            className="form-control form-control-sm"
                            value={h.cierre}
                            onChange={(e) => setDaySchedule(num, "cierre", e.target.value)}
                            style={{ maxWidth: 110 }}
                          />
                          {invalido && <span style={{ fontSize: 11, color: "#dc3545", flexShrink: 0 }}>Cierre &gt; apertura</span>}
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}

              {horarioError && <div className="alert alert-danger py-2 mb-3" style={{ fontSize: 13 }}>{horarioError}</div>}

              <div style={{ display: "flex", gap: 10, marginBottom: 8 }}>
                <button className="btn btn-outline-secondary" style={{ flex: 1, fontSize: 14 }} onClick={() => setStep(2)} disabled={saving}>
                  ← Atrás
                </button>
                <button
                  className="btn btn-primary"
                  style={{ flex: 2, background: "#2a9d8f", borderColor: "#2a9d8f", fontSize: 14, fontWeight: 600 }}
                  onClick={() => void handleSave()}
                  disabled={saving || diasAtencion.length === 0}
                >
                  {saving ? "Guardando..." : "Guardar y continuar →"}
                </button>
              </div>
              <button className="btn btn-link w-100" style={{ color: "#9ba3ac", fontSize: 13 }} onClick={handleSkip}>
                Completar después
              </button>
            </>
          )}

          {step === 4 && (
            <div style={{ textAlign: "center", padding: "8px 0" }}>
              <div
                style={{
                  width: 72,
                  height: 72,
                  background: "#e1f5ee",
                  borderRadius: "50%",
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  margin: "0 auto 20px",
                }}
              >
                <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="#2a9d8f" strokeWidth="2.8" strokeLinecap="round" strokeLinejoin="round">
                  <polyline points="20 6 9 17 4 12" />
                </svg>
              </div>
              <div style={{ fontSize: 24, fontWeight: 700, color: "#1a3a4a", marginBottom: 10 }}>¡Todo listo!</div>
              <div style={{ fontSize: 14, color: "#5c6470", lineHeight: 1.7, marginBottom: 28 }}>
                Tu local <strong style={{ color: "#1a3a4a" }}>{nombreLocal}</strong> está configurado.
                <br />
                Ya podés empezar a recibir turnos.
              </div>
              <button
                className="btn btn-primary w-100"
                style={{ background: "#2a9d8f", borderColor: "#2a9d8f", padding: "11px", fontSize: 15, fontWeight: 600 }}
                onClick={handleFinish}
              >
                Ir al Dashboard 🚀
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
