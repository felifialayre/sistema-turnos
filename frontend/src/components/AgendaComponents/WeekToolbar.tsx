import { useEffect, useRef, useState } from "react";
import DatePicker from "react-datepicker";
import "react-datepicker/dist/react-datepicker.css";

import type { Employee, Service } from "@/services/types";

import { TODAY, addDays, formatMonth, getWeekStart } from "./utils/date";

type Vista = "dia" | "semana" | "mes";

interface Props {
  weekStart: Date;
  weekEnd: Date;
  selectedDay: Date;
  monthStart: Date;
  vista: Vista;
  setVista: (v: Vista) => void;
  setWeekStart: (updater: (w: Date) => Date) => void;
  setSelectedDay: (d: Date) => void;
  setMonthStart: (updater: (m: Date) => Date) => void;
  jumpToToday: () => void;
  hasEmployees: boolean;
  employees: Employee[];
  employeeFilter: string;
  setEmployeeFilter: (f: string) => void;
  services: Service[];
  serviceFilter: string;
  setServiceFilter: (f: string) => void;
}

const MESES = ["Ene","Feb","Mar","Abr","May","Jun","Jul","Ago","Sep","Oct","Nov","Dic"];
const DIAS  = ["Dom","Lun","Mar","Mié","Jue","Vie","Sáb"];
const MESES_FULL = ["Enero","Febrero","Marzo","Abril","Mayo","Junio","Julio","Agosto","Septiembre","Octubre","Noviembre","Diciembre"];

function formatDayLabel(d: Date): string {
  return `${DIAS[d.getDay()]} ${d.getDate()} ${MESES[d.getMonth()]} ${d.getFullYear()}`;
}

const VISTA_OPTIONS: { value: Vista; label: string; icon: string }[] = [
  { value: "dia",    label: "Día",    icon: "ti-calendar-event" },
  { value: "semana", label: "Semana", icon: "ti-calendar-week"  },
  { value: "mes",    label: "Mes",    icon: "ti-calendar-month" },
];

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
  selectedDay,
  monthStart,
  vista,
  setVista,
  setWeekStart,
  setSelectedDay,
  setMonthStart,
  jumpToToday,
  hasEmployees,
  employees,
  employeeFilter,
  setEmployeeFilter,
  services,
  serviceFilter,
  setServiceFilter,
}: Props) {
  const [open, setOpen] = useState(false);
  const [filtersOpen, setFiltersOpen] = useState(false);
  const [showDayPicker, setShowDayPicker] = useState(false);
  const [showWeekPicker, setShowWeekPicker] = useState(false);
  const [showMonthPicker, setShowMonthPicker] = useState(false);
  const wrapperRef = useRef<HTMLDivElement>(null);
  const filtersRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (wrapperRef.current && !wrapperRef.current.contains(e.target as Node)) {
        setOpen(false);
      }
      if (filtersRef.current && !filtersRef.current.contains(e.target as Node)) {
        setFiltersOpen(false);
      }
    };
    document.addEventListener("mousedown", handler);
    return () => document.removeEventListener("mousedown", handler);
  }, []);

  const current = VISTA_OPTIONS.find((o) => o.value === vista) ?? VISTA_OPTIONS[1];

  const activeFilterCount =
    (hasEmployees && employeeFilter !== "todos" ? 1 : 0) + (serviceFilter !== "todos" ? 1 : 0);
  const clearFilters = () => {
    setEmployeeFilter("todos");
    setServiceFilter("todos");
  };

  const navPrev = () => {
    if (vista === "semana") setWeekStart((w) => addDays(w, -7));
    else if (vista === "dia") setSelectedDay(addDays(selectedDay, -1));
    else setMonthStart((m) => new Date(m.getFullYear(), m.getMonth() - 1, 1));
  };
  const navNext = () => {
    if (vista === "semana") setWeekStart((w) => addDays(w, 7));
    else if (vista === "dia") setSelectedDay(addDays(selectedDay, 1));
    else setMonthStart((m) => new Date(m.getFullYear(), m.getMonth() + 1, 1));
  };

  const label =
    vista === "semana"
      ? `${formatMonth(weekStart)} · ${weekStart.getDate()} – ${weekEnd.getDate()}`
      : vista === "dia"
        ? formatDayLabel(selectedDay)
        : `${MESES_FULL[monthStart.getMonth()]} ${monthStart.getFullYear()}`;

  return (
    <div className="d-flex align-items-center gap-3 mb-3 flex-wrap">

      {/* view selector — dropdown custom */}
      <div ref={wrapperRef} style={{ position: "relative", display: "inline-block" }}>
        <button
          onClick={() => setOpen((o) => !o)}
          style={{
            display: "flex",
            alignItems: "center",
            gap: 6,
            padding: "5px 12px",
            fontSize: 13,
            fontWeight: 500,
            border: "0.5px solid var(--gray-200, #e5e7eb)",
            borderRadius: 8,
            background: "#fff",
            color: "var(--gray-700, #374151)",
            cursor: "pointer",
          }}
        >
          <i className={`ti ${current.icon}`} aria-hidden="true" style={{ fontSize: 15 }} />
          {current.label}
          <i className="ti ti-chevron-down" aria-hidden="true" style={{ fontSize: 13, color: "var(--gray-400, #9ca3af)" }} />
        </button>

        {open && (
          <div
            style={{
              position: "absolute",
              top: "calc(100% + 4px)",
              left: 0,
              zIndex: 100,
              background: "#fff",
              border: "0.5px solid var(--gray-200, #e5e7eb)",
              borderRadius: 8,
              overflow: "hidden",
              minWidth: 130,
              boxShadow: "0 4px 12px rgba(0,0,0,0.08)",
            }}
          >
            {VISTA_OPTIONS.map((opt) => (
              <button
                key={opt.value}
                onClick={() => { setVista(opt.value); setOpen(false); }}
                style={{
                  display: "flex",
                  alignItems: "center",
                  gap: 8,
                  width: "100%",
                  padding: "8px 12px",
                  fontSize: 13,
                  fontWeight: opt.value === vista ? 500 : 400,
                  background: opt.value === vista ? "var(--gray-50, #f9fafb)" : "transparent",
                  border: "none",
                  color: "var(--gray-700, #374151)",
                  cursor: "pointer",
                  textAlign: "left",
                }}
                onMouseEnter={(e) => { (e.currentTarget as HTMLButtonElement).style.background = "var(--gray-50, #f9fafb)"; }}
                onMouseLeave={(e) => { (e.currentTarget as HTMLButtonElement).style.background = opt.value === vista ? "var(--gray-50, #f9fafb)" : "transparent"; }}
              >
                <i className={`ti ${opt.icon}`} aria-hidden="true" style={{ fontSize: 15, color: "var(--gray-400, #9ca3af)" }} />
                {opt.label}
              </button>
            ))}
          </div>
        )}
      </div>

      {/* Navegation */}
      <div className="d-flex align-items-center gap-1" style={{ position: "relative" }}>
        <button className="btn btn-outline-secondary btn-sm px-2" onClick={navPrev}>‹</button>

        {vista === "dia" ? (
          <>
            <button
              onClick={() => setShowDayPicker((v) => !v)}
              style={{
                fontSize: 14,
                fontWeight: 500,
                minWidth: 200,
                textAlign: "center",
                background: "none",
                border: "none",
                cursor: "pointer",
                color: "var(--gray-800, #1f2937)",
                padding: "4px 8px",
                borderRadius: 6,
                transition: "background .15s",
              }}
              onMouseEnter={(e) => { (e.currentTarget as HTMLButtonElement).style.background = "var(--gray-100, #f3f4f6)"; }}
              onMouseLeave={(e) => { (e.currentTarget as HTMLButtonElement).style.background = "none"; }}
            >
              {label} ▾
            </button>
            {showDayPicker && (
              <div style={{ position: "absolute", top: "calc(100% + 6px)", left: "50%", transform: "translateX(-50%)", zIndex: 200 }}>
                <DatePicker
                  selected={selectedDay}
                  onChange={(date: Date | null) => {
                    if (date) {
                      setSelectedDay(date);
                      setShowDayPicker(false);
                    }
                  }}
                  inline
                  onClickOutside={() => setShowDayPicker(false)}
                  onKeyDown={(e) => e.preventDefault()}
                  autoComplete="new-password"
                />
              </div>
            )}
          </>
        ) : vista === "semana" ? (
          <>
            <button
              onClick={() => setShowWeekPicker((v) => !v)}
              style={{
                fontSize: 14,
                fontWeight: 500,
                minWidth: 160,
                textAlign: "center",
                background: "none",
                border: "none",
                cursor: "pointer",
                color: "var(--gray-800, #1f2937)",
                padding: "4px 8px",
                borderRadius: 6,
                transition: "background .15s",
              }}
              onMouseEnter={(e) => { (e.currentTarget as HTMLButtonElement).style.background = "var(--gray-100, #f3f4f6)"; }}
              onMouseLeave={(e) => { (e.currentTarget as HTMLButtonElement).style.background = "none"; }}
            >
              {label} ▾
            </button>
            {showWeekPicker && (
              <div style={{ position: "absolute", top: "calc(100% + 6px)", left: "50%", transform: "translateX(-50%)", zIndex: 200 }}>
                <DatePicker
                  selected={weekStart}
                  onChange={(date: Date | null) => {
                    if (date) {
                      setWeekStart(() => getWeekStart(date));
                      setShowWeekPicker(false);
                    }
                  }}
                  inline
                  showWeekNumbers
                  onClickOutside={() => setShowWeekPicker(false)}
                  onKeyDown={(e) => e.preventDefault()}
                  autoComplete="new-password"
                />
              </div>
            )}
          </>
        ) : (
          <>
            <button
              onClick={() => setShowMonthPicker((v) => !v)}
              style={{
                fontSize: 14,
                fontWeight: 500,
                minWidth: 200,
                textAlign: "center",
                background: "none",
                border: "none",
                cursor: "pointer",
                color: "var(--gray-800, #1f2937)",
                padding: "4px 8px",
                borderRadius: 6,
                transition: "background .15s",
              }}
              onMouseEnter={(e) => { (e.currentTarget as HTMLButtonElement).style.background = "var(--gray-100, #f3f4f6)"; }}
              onMouseLeave={(e) => { (e.currentTarget as HTMLButtonElement).style.background = "none"; }}
            >
              {label} ▾
            </button>
            {showMonthPicker && (
              <div style={{ position: "absolute", top: "calc(100% + 6px)", left: "50%", transform: "translateX(-50%)", zIndex: 200 }}>
                <DatePicker
                  selected={monthStart}
                  onChange={(date: Date | null) => {
                    if (date) {
                      setMonthStart(() => new Date(date.getFullYear(), date.getMonth(), 1));
                      setShowMonthPicker(false);
                    }
                  }}
                  inline
                  showMonthYearPicker
                  onClickOutside={() => setShowMonthPicker(false)}
                  onKeyDown={(e) => e.preventDefault()}
                  autoComplete="new-password"
                />
              </div>
            )}
          </>
        )}

        <button className="btn btn-outline-secondary btn-sm px-2" onClick={navNext}>›</button>
      </div>

      <button className="btn btn-outline-secondary btn-sm" onClick={() => {
        jumpToToday();
        setSelectedDay(new Date(TODAY));
        setMonthStart(() => new Date(TODAY.getFullYear(), TODAY.getMonth(), 1));
      }}>
        Hoy
      </button>

      {(hasEmployees || services.length > 0) && (
        <div ref={filtersRef} style={{ position: "relative", display: "inline-block" }}>
          <button
            onClick={() => setFiltersOpen((o) => !o)}
            style={{
              display: "flex",
              alignItems: "center",
              gap: 6,
              padding: "5px 12px",
              fontSize: 13,
              fontWeight: 500,
              border: "0.5px solid var(--gray-200, #e5e7eb)",
              borderRadius: 8,
              background: activeFilterCount > 0 ? "var(--teal-50, #f0fdfa)" : "#fff",
              color: activeFilterCount > 0 ? "var(--teal-600, #0d9488)" : "var(--gray-700, #374151)",
              cursor: "pointer",
            }}
          >
            Filtros
            {activeFilterCount > 0 && (
              <span
                style={{
                  display: "inline-flex",
                  alignItems: "center",
                  justifyContent: "center",
                  minWidth: 18,
                  height: 18,
                  padding: "0 5px",
                  fontSize: 11,
                  fontWeight: 600,
                  borderRadius: 9,
                  background: "var(--teal-500, #14b8a6)",
                  color: "#fff",
                }}
              >
                {activeFilterCount}
              </span>
            )}
            <span
              aria-hidden="true"
              style={{
                display: "inline-block",
                fontSize: 15,
                lineHeight: 1,
                color: activeFilterCount > 0 ? "var(--teal-500, #14b8a6)" : "var(--gray-400, #9ca3af)",
                transform: filtersOpen ? "rotate(90deg)" : "rotate(0deg)",
                transition: "transform .15s ease",
              }}
            >
              ›
            </span>
          </button>

          {filtersOpen && (
            <div
              style={{
                position: "absolute",
                top: "calc(100% + 4px)",
                left: 0,
                zIndex: 100,
                background: "#fff",
                border: "0.5px solid var(--gray-200, #e5e7eb)",
                borderRadius: 10,
                padding: 14,
                minWidth: 260,
                maxWidth: 340,
                boxShadow: "0 4px 16px rgba(0,0,0,0.1)",
              }}
            >
              {hasEmployees && (
                <div style={{ marginBottom: services.length > 0 ? 14 : 0 }}>
                  <div style={{ fontSize: 11, fontWeight: 600, letterSpacing: 0.4, textTransform: "uppercase", color: "var(--gray-500, #6b7280)", marginBottom: 8 }}>
                    Empleado
                  </div>
                  <div className="d-flex gap-1 flex-wrap">
                    <button style={chipStyle(employeeFilter === "todos")} onClick={() => setEmployeeFilter("todos")}>Todos</button>
                    <button style={chipStyle(employeeFilter === "prestador")} onClick={() => setEmployeeFilter("prestador")}>Sin empleado</button>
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
                </div>
              )}

              {services.length > 0 && (
                <div>
                  <div style={{ fontSize: 11, fontWeight: 600, letterSpacing: 0.4, textTransform: "uppercase", color: "var(--gray-500, #6b7280)", marginBottom: 8 }}>
                    Servicio
                  </div>
                  <div className="d-flex gap-1 flex-wrap">
                    <button style={chipStyle(serviceFilter === "todos")} onClick={() => setServiceFilter("todos")}>Todos</button>
                    {services.map((s) => (
                      <button
                        key={s.id}
                        style={chipStyle(serviceFilter === String(s.id))}
                        onClick={() => setServiceFilter(String(s.id))}
                      >
                        {s.name}
                      </button>
                    ))}
                  </div>
                </div>
              )}

              {activeFilterCount > 0 && (
                <div style={{ marginTop: 14, paddingTop: 10, borderTop: "0.5px solid var(--gray-200, #e5e7eb)", textAlign: "right" }}>
                  <button
                    onClick={clearFilters}
                    style={{ background: "none", border: "none", padding: 0, fontSize: 12, fontWeight: 500, color: "var(--teal-600, #0d9488)", cursor: "pointer" }}
                  >
                    Limpiar filtros
                  </button>
                </div>
              )}
            </div>
          )}
        </div>
      )}
    </div>
  );
}

export { TODAY, getWeekStart };
