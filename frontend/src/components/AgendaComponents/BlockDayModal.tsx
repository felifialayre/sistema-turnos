import type { BlockDayPreview, BlockedDayDetail, BlockedTimeRange } from "@/services/appointmentsApi";
import type { Employee } from "@/services/types";

interface Props {
  blockingDay: string | null;
  employees: Employee[];
  blockedDetailsByDate: Record<string, BlockedDayDetail[]>;
  blockedRangesByDate: Record<string, BlockedTimeRange[]>;
  blockPreview: BlockDayPreview | null;
  blockReason: string;
  setBlockReason: (v: string) => void;
  blockLoading: boolean;
  blockError: string | null;
  blockMode: "day" | "range";
  setBlockMode: (m: "day" | "range") => void;
  blockTab: "create" | "existing";
  setBlockTab: (t: "create" | "existing") => void;
  rangeStart: string;
  setRangeStart: (v: string) => void;
  rangeEnd: string;
  setRangeEnd: (v: string) => void;
  selectedEmployeeId: string;
  setSelectedEmployeeId: (v: string) => void;
  onClose: () => void;
  onConfirmBlockTimeRange: () => void;
  onDeleteBlockedTimeRange: (id: number) => void;
  onDeleteDayBlock: (employeeId: number | null) => void;
  onConfirmBlockDay: (cancelExisting?: boolean) => void;
  onUnblockDay: () => void;
}

export function BlockDayModal(p: Props) {
  if (!p.blockingDay) return null;

  const dayBlocks = p.blockedDetailsByDate[p.blockingDay] ?? [];
  const ranges = p.blockedRangesByDate[p.blockingDay] ?? [];
  const totalExisting = dayBlocks.length + ranges.length;
  const hasEmployeeFilter = p.selectedEmployeeId && p.selectedEmployeeId !== "all";

  return (
    <div
      style={{
        position: "fixed",
        inset: 0,
        background: "rgba(0,0,0,.5)",
        zIndex: 1100,
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
      }}
      onClick={p.onClose}
    >
      <div
        className="card-soft p-4"
        style={{ width: "100%", maxWidth: 440, background: "#fff", borderRadius: 16 }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="d-flex justify-content-between align-items-center mb-3">
          <h5 className="mb-0 fw-bold" style={{ color: "var(--navy-900)" }}>
            {p.blockPreview?.alreadyBlocked ? "🔓 " : "🔒 "}
            {new Date(p.blockingDay + "T12:00:00").toLocaleDateString("es-AR", {
              weekday: "long",
              day: "numeric",
              month: "long",
            })}
          </h5>
          <button
            onClick={p.onClose}
            style={{
              background: "none",
              border: "none",
              fontSize: 20,
              cursor: "pointer",
              color: "var(--gray-400)",
            }}
          >
            ×
          </button>
        </div>

        {p.blockError && (
          <div className="alert alert-danger py-2" style={{ fontSize: 13 }}>
            {p.blockError}
          </div>
        )}

        {/* Tabs crear / existentes */}
        <div className="d-flex gap-2 mb-3" role="tablist" aria-label="Vista del modal">
          <button
            type="button"
            role="tab"
            aria-selected={p.blockTab === "create"}
            className={`btn btn-sm flex-fill ${p.blockTab === "create" ? "btn-teal" : "btn-outline-secondary"}`}
            onClick={() => p.setBlockTab("create")}
            disabled={p.blockLoading}
          >
            Crear bloqueo
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={p.blockTab === "existing"}
            className={`btn btn-sm flex-fill ${p.blockTab === "existing" ? "btn-teal" : "btn-outline-secondary"}`}
            onClick={() => totalExisting > 0 && p.setBlockTab("existing")}
            disabled={p.blockLoading || totalExisting === 0}
            title={totalExisting === 0 ? "No hay bloqueos en este día" : undefined}
            style={totalExisting === 0 ? { opacity: 0.5, cursor: "not-allowed" } : undefined}
          >
            Bloqueos existentes{totalExisting > 0 ? ` (${totalExisting})` : ""}
          </button>
        </div>

        {p.blockTab === "existing" ? (
          <>
            {dayBlocks.length > 0 && (
              <div className="mb-3">
                <div style={{ fontSize: 12, fontWeight: 600, color: "var(--gray-700)", marginBottom: 6 }}>
                  Bloqueos de día completo
                </div>
                <ul style={{ listStyle: "none", padding: 0, margin: 0 }}>
                  {dayBlocks.map((b) => (
                    <li
                      key={`day-${b.employeeId ?? "global"}`}
                      style={{
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "space-between",
                        padding: "6px 0",
                        borderTop: "1px solid #f1f3f5",
                        fontSize: 13,
                      }}
                    >
                      <div>
                        <b>🔒 Día completo</b>{" "}
                        <span style={{ color: "var(--gray-500)" }}>· {b.employeeName ?? "Todo el local"}</span>
                        {b.reason && <div style={{ fontSize: 12, color: "var(--gray-500)" }}>{b.reason}</div>}
                      </div>
                      <button
                        className="btn btn-sm btn-outline-danger"
                        onClick={() => p.onDeleteDayBlock(b.employeeId)}
                        disabled={p.blockLoading}
                        title="Eliminar bloqueo de día"
                      >
                        Eliminar
                      </button>
                    </li>
                  ))}
                </ul>
              </div>
            )}

            {ranges.length > 0 && (
              <div className="mb-3">
                <div style={{ fontSize: 12, fontWeight: 600, color: "var(--gray-700)", marginBottom: 6 }}>
                  Rangos horarios bloqueados
                </div>
                <ul style={{ listStyle: "none", padding: 0, margin: 0 }}>
                  {ranges.map((r) => (
                    <li
                      key={`range-${r.id}`}
                      style={{
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "space-between",
                        padding: "6px 0",
                        borderTop: "1px solid #f1f3f5",
                        fontSize: 13,
                      }}
                    >
                      <div>
                        <b>
                          {r.startTime}–{r.endTime}
                        </b>{" "}
                        <span style={{ color: "var(--gray-500)" }}>· {r.employeeName ?? "Todo el local"}</span>
                        {r.reason && <div style={{ fontSize: 12, color: "var(--gray-500)" }}>{r.reason}</div>}
                      </div>
                      <button
                        className="btn btn-sm btn-outline-danger"
                        onClick={() => p.onDeleteBlockedTimeRange(r.id)}
                        disabled={p.blockLoading}
                        title="Eliminar rango"
                      >
                        Eliminar
                      </button>
                    </li>
                  ))}
                </ul>
              </div>
            )}

            <div className="d-flex justify-content-end">
              <button className="btn btn-outline-secondary btn-sm" onClick={p.onClose}>
                Cerrar
              </button>
            </div>
          </>
        ) : (
          <>
            {/* Selector de empleado */}
            <div className="mb-3">
              <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                ¿A quién afecta el bloqueo?
              </label>
              <select
                className="form-select form-select-sm"
                value={p.selectedEmployeeId}
                onChange={(e) => {
                  const val = e.target.value;
                  p.setSelectedEmployeeId(val);
                }}
                style={{ fontSize: 13 }}
                disabled={p.blockLoading}
              >
                <option value="all">Todo el local (Universal)</option>
                {p.employees.map((emp) => (
                  <option key={emp.id} value={emp.id}>
                    {emp.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="mb-3 d-flex gap-2" role="group" aria-label="Tipo de bloqueo">
              <button
                type="button"
                className={`btn btn-sm flex-fill ${p.blockMode === "day" ? "btn-dark" : "btn-outline-secondary"}`}
                onClick={() => p.setBlockMode("day")}
                disabled={p.blockLoading}
              >
                Día completo
              </button>
              <button
                type="button"
                className={`btn btn-sm flex-fill ${p.blockMode === "range" ? "btn-dark" : "btn-outline-secondary"}`}
                onClick={() => p.setBlockMode("range")}
                disabled={p.blockLoading}
              >
                Rango horario
              </button>
            </div>

            {p.blockMode === "range" ? (
              <>
                <div className="row g-2 mb-2">
                  <div className="col-6">
                    <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                      Inicio
                    </label>
                    <input
                      type="time"
                      className="form-control form-control-sm"
                      value={p.rangeStart}
                      onChange={(e) => p.setRangeStart(e.target.value)}
                      disabled={p.blockLoading}
                    />
                  </div>
                  <div className="col-6">
                    <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                      Fin
                    </label>
                    <input
                      type="time"
                      className="form-control form-control-sm"
                      value={p.rangeEnd}
                      onChange={(e) => p.setRangeEnd(e.target.value)}
                      disabled={p.blockLoading}
                    />
                  </div>
                </div>
                <div className="mb-3">
                  <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                    Motivo (opcional)
                  </label>
                  <input
                    className="form-control form-control-sm"
                    value={p.blockReason}
                    onChange={(e) => p.setBlockReason(e.target.value)}
                    placeholder="Ej: almuerzo, reunión..."
                    disabled={p.blockLoading}
                  />
                </div>

                <div className="d-flex justify-content-end gap-2">
                  <button className="btn btn-outline-secondary btn-sm" onClick={p.onClose} disabled={p.blockLoading}>
                    Cerrar
                  </button>
                  <button className="btn btn-dark btn-sm" onClick={p.onConfirmBlockTimeRange} disabled={p.blockLoading}>
                    {p.blockLoading ? "Procesando..." : "Bloquear rango"}
                  </button>
                </div>
              </>
            ) : p.blockLoading && !p.blockPreview ? (
              <p style={{ color: "var(--gray-600)", fontSize: 14 }}>Consultando información...</p>
            ) : (
              p.blockPreview &&
              (p.blockPreview.alreadyBlocked ? (
                <>
                  <p style={{ fontSize: 14, color: "var(--gray-700)" }}>
                    Este día está <b>bloqueado</b> para {hasEmployeeFilter ? "este empleado" : "el local"}.
                  </p>
                  {p.blockPreview.affectedAppointments > 0 && (
                    <div className="alert alert-info py-2" style={{ fontSize: 13 }}>
                      ℹ️ Hay <b>{p.blockPreview.affectedAppointments} turno(s)</b> activos:{" "}
                      {p.blockPreview.clientNames.join(", ")}.
                    </div>
                  )}
                  <div className="d-flex justify-content-end gap-2 mt-3">
                    <button className="btn btn-outline-secondary btn-sm" onClick={p.onClose}>
                      Cerrar
                    </button>
                    <button className="btn btn-success btn-sm" onClick={p.onUnblockDay}>
                      Desbloquear día
                    </button>
                  </div>
                </>
              ) : (
                <>
                  {p.blockPreview.affectedAppointments === 0 ? (
                    <p style={{ fontSize: 14, color: "var(--gray-600)" }}>
                      No hay turnos activos para {hasEmployeeFilter ? "este empleado" : "esta jornada"}.
                    </p>
                  ) : (
                    <div className="mb-3">
                      <p style={{ fontSize: 14 }}>
                        Hay <b>{p.blockPreview.affectedAppointments} turno(s)</b> de{" "}
                        {hasEmployeeFilter ? "este empleado" : "varios clientes"}:{" "}
                        <span style={{ color: "var(--gray-600)" }}>{p.blockPreview.clientNames.join(", ")}</span>.
                      </p>
                      <div className="alert alert-warning py-2" style={{ fontSize: 13 }}>
                        {hasEmployeeFilter
                          ? "Para bloquear a este empleado, debés cancelar sus turnos."
                          : "Para cerrar el local, debés cancelar todos los turnos del día."}
                      </div>
                    </div>
                  )}

                  <div className="mb-3">
                    <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                      Motivo
                    </label>
                    <input
                      className="form-control"
                      value={p.blockReason}
                      onChange={(e) => p.setBlockReason(e.target.value)}
                      placeholder="Ej: feriado, enfermedad..."
                    />
                  </div>

                  <div className="d-flex flex-column gap-2">
                    {p.blockPreview.affectedAppointments > 0 && (
                      <button
                        className="btn btn-danger btn-sm fw-bold"
                        disabled={p.blockLoading || !p.blockReason.trim()}
                        onClick={() => p.onConfirmBlockDay(true)}
                      >
                        {p.blockLoading ? "Procesando..." : "Cancelar turnos y Bloquear"}
                      </button>
                    )}

                    <button
                      className="btn btn-outline-danger btn-sm"
                      disabled={p.blockLoading}
                      onClick={() => p.onConfirmBlockDay(false)}
                    >
                      {p.blockPreview.affectedAppointments > 0
                        ? "Bloquear sin cancelar (solo preventivo)"
                        : "Confirmar bloqueo"}
                    </button>

                    <button
                      className="btn btn-link btn-sm text-decoration-none text-secondary"
                      onClick={p.onClose}
                      disabled={p.blockLoading}
                    >
                      Cerrar
                    </button>
                  </div>
                </>
              ))
            )}
          </>
        )}
      </div>
    </div>
  );
}
