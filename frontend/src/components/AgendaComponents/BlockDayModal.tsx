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

export function BlockDayModal(props: Props) {
  if (!props.blockingDay) return null;

  const dayBlocks = props.blockedDetailsByDate[props.blockingDay] ?? [];
  const ranges = props.blockedRangesByDate[props.blockingDay] ?? [];
  const totalExisting = dayBlocks.length + ranges.length;
  const hasEmployeeFilter = props.selectedEmployeeId && props.selectedEmployeeId !== "all";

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
      onClick={props.onClose}
    >
      <div
        className="card-soft p-4"
        style={{ width: "100%", maxWidth: 440, background: "#fff", borderRadius: 16 }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="d-flex justify-content-between align-items-center mb-3">
          <h5 className="mb-0 fw-bold" style={{ color: "var(--navy-900)" }}>
            {props.blockPreview?.alreadyBlocked ? "🔓 " : "🔒 "}
            {new Date(props.blockingDay + "T12:00:00").toLocaleDateString("es-AR", {
              weekday: "long",
              day: "numeric",
              month: "long",
            })}
          </h5>
          <button
            onClick={props.onClose}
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

        {props.blockError && (
          <div className="alert alert-danger py-2" style={{ fontSize: 13 }}>
            {props.blockError}
          </div>
        )}

        {/* Create/existing tabs */}
        <div className="d-flex gap-2 mb-3" role="tablist" aria-label="Vista del modal">
          <button
            type="button"
            role="tab"
            aria-selected={props.blockTab === "create"}
            className={`btn btn-sm flex-fill ${props.blockTab === "create" ? "btn-teal" : "btn-outline-secondary"}`}
            onClick={() => props.setBlockTab("create")}
            disabled={props.blockLoading}
          >
            Crear bloqueo
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={props.blockTab === "existing"}
            className={`btn btn-sm flex-fill ${props.blockTab === "existing" ? "btn-teal" : "btn-outline-secondary"}`}
            onClick={() => totalExisting > 0 && props.setBlockTab("existing")}
            disabled={props.blockLoading || totalExisting === 0}
            title={totalExisting === 0 ? "No hay bloqueos en este día" : undefined}
            style={totalExisting === 0 ? { opacity: 0.5, cursor: "not-allowed" } : undefined}
          >
            Bloqueos existentes{totalExisting > 0 ? ` (${totalExisting})` : ""}
          </button>
        </div>

        {props.blockTab === "existing" ? (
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
                        onClick={() => props.onDeleteDayBlock(b.employeeId)}
                        disabled={props.blockLoading}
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
                        onClick={() => props.onDeleteBlockedTimeRange(r.id)}
                        disabled={props.blockLoading}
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
              <button className="btn btn-outline-secondary btn-sm" onClick={props.onClose}>
                Cerrar
              </button>
            </div>
          </>
        ) : (
          <>
            {/* Employee selector */}
            <div className="mb-3">
              <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                ¿A quién afecta el bloqueo?
              </label>
              <select
                className="form-select form-select-sm"
                value={props.selectedEmployeeId}
                onChange={(e) => {
                  const val = e.target.value;
                  props.setSelectedEmployeeId(val);
                }}
                style={{ fontSize: 13 }}
                disabled={props.blockLoading}
              >
                <option value="all">Todo el local (Universal)</option>
                {props.employees.map((emp) => (
                  <option key={emp.id} value={emp.id}>
                    {emp.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="mb-3 d-flex gap-2" role="group" aria-label="Tipo de bloqueo">
              <button
                type="button"
                className={`btn btn-sm flex-fill ${props.blockMode === "day" ? "btn-dark" : "btn-outline-secondary"}`}
                onClick={() => props.setBlockMode("day")}
                disabled={props.blockLoading}
              >
                Día completo
              </button>
              <button
                type="button"
                className={`btn btn-sm flex-fill ${props.blockMode === "range" ? "btn-dark" : "btn-outline-secondary"}`}
                onClick={() => props.setBlockMode("range")}
                disabled={props.blockLoading}
              >
                Rango horario
              </button>
            </div>

            {props.blockMode === "range" ? (
              <>
                <div className="row g-2 mb-2">
                  <div className="col-6">
                    <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                      Inicio
                    </label>
                    <input
                      type="time"
                      className="form-control form-control-sm"
                      value={props.rangeStart}
                      onChange={(e) => props.setRangeStart(e.target.value)}
                      disabled={props.blockLoading}
                    />
                  </div>
                  <div className="col-6">
                    <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                      Fin
                    </label>
                    <input
                      type="time"
                      className="form-control form-control-sm"
                      value={props.rangeEnd}
                      onChange={(e) => props.setRangeEnd(e.target.value)}
                      disabled={props.blockLoading}
                    />
                  </div>
                </div>
                <div className="mb-3">
                  <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                    Motivo (opcional)
                  </label>
                  <input
                    className="form-control form-control-sm"
                    value={props.blockReason}
                    onChange={(e) => props.setBlockReason(e.target.value)}
                    placeholder="Ej: almuerzo, reunión..."
                    disabled={props.blockLoading}
                  />
                </div>

                <div className="d-flex justify-content-end gap-2">
                  <button className="btn btn-outline-secondary btn-sm" onClick={props.onClose} disabled={props.blockLoading}>
                    Cerrar
                  </button>
                  <button className="btn btn-dark btn-sm" onClick={props.onConfirmBlockTimeRange} disabled={props.blockLoading}>
                    {props.blockLoading ? "Procesando..." : "Bloquear rango"}
                  </button>
                </div>
              </>
            ) : props.blockLoading && !props.blockPreview ? (
              <p style={{ color: "var(--gray-600)", fontSize: 14 }}>Consultando información...</p>
            ) : (
              props.blockPreview &&
              (props.blockPreview.alreadyBlocked ? (
                <>
                  <p style={{ fontSize: 14, color: "var(--gray-700)" }}>
                    Este día está <b>bloqueado</b> para {hasEmployeeFilter ? "este empleado" : "el local"}.
                  </p>
                  {props.blockPreview.affectedAppointments > 0 && (
                    <div className="alert alert-info py-2" style={{ fontSize: 13 }}>
                      ℹ️ Hay <b>{props.blockPreview.affectedAppointments} turno(s)</b> activos:{" "}
                      {props.blockPreview.clientNames.join(", ")}.
                    </div>
                  )}
                  <div className="d-flex justify-content-end gap-2 mt-3">
                    <button className="btn btn-outline-secondary btn-sm" onClick={props.onClose}>
                      Cerrar
                    </button>
                    <button className="btn btn-success btn-sm" onClick={props.onUnblockDay}>
                      Desbloquear día
                    </button>
                  </div>
                </>
              ) : (
                <>
                  {props.blockPreview.affectedAppointments === 0 ? (
                    <p style={{ fontSize: 14, color: "var(--gray-600)" }}>
                      No hay turnos activos para {hasEmployeeFilter ? "este empleado" : "esta jornada"}.
                    </p>
                  ) : (
                    <div className="mb-3">
                      <p style={{ fontSize: 14 }}>
                        Hay <b>{props.blockPreview.affectedAppointments} turno(s)</b> de{" "}
                        {hasEmployeeFilter ? "este empleado" : "varios clientes"}:{" "}
                        <span style={{ color: "var(--gray-600)" }}>{props.blockPreview.clientNames.join(", ")}</span>.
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
                      value={props.blockReason}
                      onChange={(e) => props.setBlockReason(e.target.value)}
                      placeholder="Ej: feriado, enfermedad..."
                    />
                  </div>

                  <div className="d-flex flex-column gap-2">
                    {props.blockPreview.affectedAppointments > 0 && (
                      <button
                        className="btn btn-danger btn-sm fw-bold"
                        disabled={props.blockLoading || !props.blockReason.trim()}
                        onClick={() => props.onConfirmBlockDay(true)}
                      >
                        {props.blockLoading ? "Procesando..." : "Cancelar turnos y Bloquear"}
                      </button>
                    )}

                    <button
                      className="btn btn-outline-danger btn-sm"
                      disabled={props.blockLoading}
                      onClick={() => props.onConfirmBlockDay(false)}
                    >
                      {props.blockPreview.affectedAppointments > 0
                        ? "Bloquear sin cancelar (solo preventivo)"
                        : "Confirmar bloqueo"}
                    </button>

                    <button
                      className="btn btn-link btn-sm text-decoration-none text-secondary"
                      onClick={props.onClose}
                      disabled={props.blockLoading}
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
