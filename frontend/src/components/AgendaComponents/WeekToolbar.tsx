import type { Employee } from "@/services/types";

import { TODAY, addDays, formatMonth, getWeekStart } from "./utils/date";

interface Props {
  weekStart: Date;
  weekEnd: Date;
  setWeekStart: (updater: (w: Date) => Date) => void;
  jumpToToday: () => void;
  hasEmployees: boolean;
  employees: Employee[];
  employeeFilter: string;
  setEmployeeFilter: (f: string) => void;
}

const chipStyle = (active: boolean) => ({
  fontSize: 12,
  padding: "3px 12px",
  borderRadius: 20,
  border: "1px solid",
  borderColor: active ? "var(--teal-400)" : "var(--gray-200)",
  background: active ? "var(--teal-50, #f0fdfa)" : "#fff",
  color: active ? "var(--teal-600)" : "var(--gray-600)",
  cursor: "pointer" as const,
  fontWeight: active ? 600 : 400,
});

export function WeekToolbar({
  weekStart,
  weekEnd,
  setWeekStart,
  jumpToToday,
  hasEmployees,
  employees,
  employeeFilter,
  setEmployeeFilter,
}: Props) {
  return (
    <div className="d-flex align-items-center gap-3 mb-3 flex-wrap">
      <div className="d-flex align-items-center gap-1">
        <button className="btn btn-outline-secondary btn-sm px-2" onClick={() => setWeekStart((w) => addDays(w, -7))}>
          ‹
        </button>
        <span style={{ fontSize: 14, fontWeight: 500, minWidth: 160, textAlign: "center" }}>
          {formatMonth(weekStart)} · {weekStart.getDate()} – {weekEnd.getDate()}
        </span>
        <button className="btn btn-outline-secondary btn-sm px-2" onClick={() => setWeekStart((w) => addDays(w, 7))}>
          ›
        </button>
      </div>
      <button className="btn btn-outline-secondary btn-sm" onClick={jumpToToday}>
        Hoy
      </button>

      {hasEmployees && (
        <div className="d-flex gap-1 flex-wrap">
          <button style={chipStyle(employeeFilter === "todos")} onClick={() => setEmployeeFilter("todos")}>
            Todos
          </button>
          <button style={chipStyle(employeeFilter === "prestador")} onClick={() => setEmployeeFilter("prestador")}>
            Sin empleado
          </button>
          {employees.map((e) => (
            <button
              key={e.id}
              style={chipStyle(employeeFilter === String(e.id))}
              onClick={() => setEmployeeFilter(String(e.id))}
            >
              {e.providerProfile ? `${e.name} (yo)` : e.name}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

export { TODAY, getWeekStart };
