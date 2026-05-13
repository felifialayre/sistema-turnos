import { useCallback, useEffect, useRef, useState } from "react";
import { Alert } from "react-bootstrap";
import DatePicker from "react-datepicker";
import "react-datepicker/dist/react-datepicker.css";

import { useAuth } from "@/models/auth/AuthContext";
import {
  type Appointment,
  type AppointmentCreatePayload,
  type BlockDayPreview,
  type BlockedDayDetail,
  type BlockedTimeRange,
  appointmentsApi,
} from "@/services/appointmentsApi";
import { LS_EMPLOYEES_SYNC, employeesApi } from "@/services/employeesApi";
import { scheduleApi } from "@/services/scheduleApi";
import { servicesApi } from "@/services/servicesApi";
import type { Employee, EmployeeAvailabilityConfig, Service } from "@/services/types";

const TODAY = new Date();
TODAY.setHours(0, 0, 0, 0);

function toDateString(d: Date): string {
  return d.toISOString().slice(0, 10);
}

function getWeekStart(d: Date): Date {
  const day = d.getDay();
  const diff = day === 0 ? -6 : 1 - day;
  const monday = new Date(d);
  monday.setDate(d.getDate() + diff);
  monday.setHours(0, 0, 0, 0);
  return monday;
}

function addDays(d: Date, n: number): Date {
  const r = new Date(d);
  r.setDate(r.getDate() + n);
  return r;
}

function formatDayHeader(d: Date): { dow: string; num: number } {
  const dows = ["Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb"];
  return { dow: dows[d.getDay()], num: d.getDate() };
}

function formatMonth(d: Date): string {
  const months = ["Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"];
  return `${months[d.getMonth()]} ${d.getFullYear()}`;
}

const HOUR_HEIGHT = 64;

function timeToMinutes(t: string): number {
  const [h, m] = t.split(":").map(Number);
  return h * 60 + m;
}

const BLOCK_COLORS = [
  { bg: "#e0f7f4", border: "#14b8a6", text: "#0f766e" },
  { bg: "#fef9c3", border: "#eab308", text: "#854d0e" },
  { bg: "#fce7f3", border: "#ec4899", text: "#9d174d" },
  { bg: "#ede9fe", border: "#8b5cf6", text: "#5b21b6" },
  { bg: "#dbeafe", border: "#3b82f6", text: "#1e40af" },
];

function getColor(id: number | null, colorMap: Map<number | null, number>) {
  const idx = colorMap.get(id) ?? 0;
  return BLOCK_COLORS[idx];
}

function AppointmentBlock({ 
  appt, colorMap, col, totalCols, providerName, onClick, gridStartMin 
}: { 
  appt: Appointment; colorMap: Map<number | null, number>; col: number; totalCols: number; providerName: string; onClick: () => void; gridStartMin: number; 
}) {
  const startMin = timeToMinutes(appt.startTime);
  const endMin = timeToMinutes(appt.endTime);
  const top = ((startMin - gridStartMin) / 60) * HOUR_HEIGHT;
  const height = Math.max(((endMin - startMin) / 60) * HOUR_HEIGHT, 20);
  const color = getColor(appt.employeeId, colorMap);
  const colWidth = 100 / totalCols;
  const leftPct = col * colWidth;
  const isShort = height < 34;
  const isTiny = height < 22;

  return (
    <div
      title={`${appt.clientName} · ${appt.serviceName} · ${appt.startTime.slice(0, 5)} · ${appt.employeeName ?? providerName}`}
      style={{
        position: "absolute",
        top,
        left: `calc(${leftPct}% + 2px)`,
        width: `calc(${colWidth}% - 4px)`,
        height,
        background: color.bg,
        borderLeft: `3px solid ${color.border}`,
        borderRadius: 6,
        padding: isShort ? "1px 6px" : "2px 6px",
        overflow: "hidden",
        fontSize: isTiny ? 10 : 11,
        lineHeight: 1.15,
        color: color.text,
        zIndex: 2,
        cursor: "pointer",
        display: "flex",
        flexDirection: "column",
        justifyContent: "center",
      }}
      onClick={onClick}
    >
      <div style={{ fontWeight: 600, whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" }}>
        {isShort
          ? `${appt.clientName} · ${appt.startTime.slice(0, 5)}`
          : appt.clientName}
      </div>
      {!isShort && (
        <div style={{ opacity: 0.8, whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" }}>
          {appt.serviceName} · {appt.startTime.slice(0, 5)} · {appt.employeeName ?? providerName}
        </div>
      )}
    </div>
  );
}

function SlotPicker({ slots, value, onChange }: { slots: string[]; value: string; onChange: (v: string) => void }) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", handler);
    return () => document.removeEventListener("mousedown", handler);
  }, []);

  return (
    <div ref={ref} style={{ position: "relative" }}>
      <div
        className="form-control d-flex justify-content-between align-items-center"
        style={{ cursor: "pointer", userSelect: "none" }}
        onClick={() => setOpen((o) => !o)}
      >
        <span>{value || "Seleccioná un horario"}</span>
        <span style={{ fontSize: 10, color: "var(--gray-400)" }}>▼</span>
      </div>
      {open && (
        <div
          style={{
            position: "absolute",
            top: "calc(100% + 4px)",
            left: 0,
            right: 0,
            background: "#fff",
            border: "1px solid var(--gray-200)",
            borderRadius: 8,
            zIndex: 2000,
            maxHeight: 5 * 40,
            overflowY: "auto",
            boxShadow: "0 4px 12px rgba(0,0,0,.1)",
          }}
        >
          {slots.map((s) => (
            <div
              key={s}
              onClick={() => {
                onChange(s);
                setOpen(false);
              }}
              style={{
                padding: "10px 14px",
                cursor: "pointer",
                fontSize: 14,
                background: s === value ? "var(--teal-50, #f0fdfa)" : "#fff",
                color: s === value ? "var(--teal-600)" : "var(--navy-900)",
                fontWeight: s === value ? 600 : 400,
              }}
              onMouseEnter={(e) => {
                if (s !== value) (e.currentTarget as HTMLDivElement).style.background = "#f8f9fa";
              }}
              onMouseLeave={(e) => {
                if (s !== value) (e.currentTarget as HTMLDivElement).style.background = "#fff";
              }}
            >
              {s}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

function ServicePicker({
  services,
  value,
  onChange,
  isInvalid,
}: {
  services: { id: string; name: string; durationMinutes: number }[];
  value: string;
  onChange: (v: string) => void;
  isInvalid: boolean;
}) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);
  const selected = services.find((s) => String(s.id) === value);

  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", handler);
    return () => document.removeEventListener("mousedown", handler);
  }, []);

  return (
    <div ref={ref} style={{ position: "relative" }}>
      <div
        className={`form-control d-flex justify-content-between align-items-center ${isInvalid ? "is-invalid" : ""}`}
        style={{ cursor: "pointer", userSelect: "none" }}
        onClick={() => setOpen((o) => !o)}
      >
        <span style={{ color: selected ? "var(--navy-900)" : "var(--gray-400)" }}>
          {selected ? `${selected.name} (${selected.durationMinutes} min)` : "Seleccioná un servicio"}
        </span>
        <span style={{ fontSize: 10, color: "var(--gray-400)" }}>▼</span>
      </div>
      {open && (
        <div
          style={{
            position: "absolute",
            top: "calc(100% + 4px)",
            left: 0,
            right: 0,
            background: "#fff",
            border: "1px solid var(--gray-200)",
            borderRadius: 8,
            zIndex: 2000,
            maxHeight: 5 * 40,
            overflowY: "auto",
            boxShadow: "0 4px 12px rgba(0,0,0,.1)",
          }}
        >
          {services.map((s) => (
            <div
              key={s.id}
              onClick={() => {
                onChange(String(s.id));
                setOpen(false);
              }}
              style={{
                padding: "10px 14px",
                cursor: "pointer",
                fontSize: 14,
                background: String(s.id) === value ? "var(--teal-50, #f0fdfa)" : "#fff",
                color: String(s.id) === value ? "var(--teal-600)" : "var(--navy-900)",
                fontWeight: String(s.id) === value ? 600 : 400,
              }}
              onMouseEnter={(e) => {
                if (String(s.id) !== value) (e.currentTarget as HTMLDivElement).style.background = "#f8f9fa";
              }}
              onMouseLeave={(e) => {
                if (String(s.id) !== value) (e.currentTarget as HTMLDivElement).style.background = "#fff";
              }}
            >
              {s.name} ({s.durationMinutes} min)
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

function EmployeePicker({
  options,
  value,
  onChange,
  disabled,
}: {
  options: { value: string; label: string }[];
  value: string;
  onChange: (v: string) => void;
  disabled?: boolean;
}) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);
  const selected = options.find((o) => o.value === value);

  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", handler);
    return () => document.removeEventListener("mousedown", handler);
  }, []);

  return (
    <div ref={ref} style={{ position: "relative" }}>
      <div
        className="form-control d-flex justify-content-between align-items-center"
        style={{
          cursor: disabled ? "not-allowed" : "pointer",
          userSelect: "none",
          opacity: disabled ? 0.6 : 1,
          background: disabled ? "#f8f9fa" : "#fff",
        }}
        onClick={() => {
          if (!disabled) setOpen((o) => !o);
        }}
      >
        <span style={{ color: selected && selected.value !== "" ? "var(--navy-900)" : "var(--gray-400)" }}>
          {selected ? selected.label : "Seleccioná un servicio"}
        </span>
        <span style={{ fontSize: 10, color: "var(--gray-400)" }}>▼</span>
      </div>
      {open && (
        <div
          style={{
            position: "absolute",
            top: "calc(100% + 4px)",
            left: 0,
            right: 0,
            background: "#fff",
            border: "1px solid var(--gray-200)",
            borderRadius: 8,
            zIndex: 2000,
            maxHeight: 5 * 40,
            overflowY: "auto",
            boxShadow: "0 4px 12px rgba(0,0,0,.1)",
          }}
        >
          {options.map((o) => (
            <div
              key={o.value}
              onClick={() => {
                onChange(o.value);
                setOpen(false);
              }}
              style={{
                padding: "10px 14px",
                cursor: "pointer",
                fontSize: 14,
                background: o.value === value ? "var(--teal-50, #f0fdfa)" : "#fff",
                color: o.value === value ? "var(--teal-600)" : "var(--navy-900)",
                fontWeight: o.value === value ? 600 : 400,
              }}
              onMouseEnter={(e) => {
                if (o.value !== value) (e.currentTarget as HTMLDivElement).style.background = "#f8f9fa";
              }}
              onMouseLeave={(e) => {
                if (o.value !== value) (e.currentTarget as HTMLDivElement).style.background = "#fff";
              }}
            >
              {o.label}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

type TimeRangeItem = { id: number; startTime: string; endTime: string };

function computeLayout<T extends TimeRangeItem>(items: T[]): Map<number, { col: number; totalCols: number }> {
  const result = new Map<number, { col: number; totalCols: number }>();
  const sorted = [...items].sort((a, b) => timeToMinutes(a.startTime) - timeToMinutes(b.startTime));

  const clusters: T[][] = [];
  for (const appt of sorted) {
    const start = timeToMinutes(appt.startTime);
    const end = timeToMinutes(appt.endTime);
    let placed = false;
    for (const cluster of clusters) {
      const overlapsAny = cluster.some((c) => {
        const cStart = timeToMinutes(c.startTime);
        const cEnd = timeToMinutes(c.endTime);
        return start < cEnd && end > cStart;
      });
      if (overlapsAny) {
        cluster.push(appt);
        placed = true;
        break;
      }
    }
    if (!placed) clusters.push([appt]);
  }

  for (const cluster of clusters) {
    const clusterSorted = [...cluster].sort((a, b) => timeToMinutes(a.startTime) - timeToMinutes(b.startTime));
    const colEnds: number[] = [];
    const cols: number[] = [];
    for (const appt of clusterSorted) {
      const start = timeToMinutes(appt.startTime);
      const end = timeToMinutes(appt.endTime);
      let assigned = -1;
      for (let c = 0; c < colEnds.length; c++) {
        if (colEnds[c] <= start) {
          assigned = c;
          colEnds[c] = end;
          break;
        }
      }
      if (assigned === -1) {
        assigned = colEnds.length;
        colEnds.push(end);
      }
      cols.push(assigned);
    }
    const totalCols = colEnds.length;
    clusterSorted.forEach((appt, i) => {
      result.set(appt.id, { col: cols[i], totalCols });
    });
  }

  return result;
}

export default function AgendaPage() {
  const { user } = useAuth();
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [services, setServices] = useState<Service[]>([]);
  const [employees, setEmployees] = useState<Employee[]>([]);
  const [employeeServiceIds, setEmployeeServiceIds] = useState<Record<string, string[]>>({});
  const [employeeAvailability, setEmployeeAvailability] = useState<Record<string, EmployeeAvailabilityConfig[]>>({});
  const [weekStart, setWeekStart] = useState<Date>(() => getWeekStart(TODAY));
  const [selectedEmployeeFilter, setSelectedEmployeeFilter] = useState<string>("todos");
  const [selectedAppt, setSelectedAppt] = useState<Appointment | null>(null);
  const [cancelling, setCancelling] = useState(false);
  const [cancelConfirm, setCancelConfirm] = useState(false);

  // — Bloqueo de días —
  const [blockedDays, setBlockedDays] = useState<Set<string>>(new Set());
  const [blockedRangesByDate, setBlockedRangesByDate] = useState<Record<string, BlockedTimeRange[]>>({});
  const [blockedDetailsByDate, setBlockedDetailsByDate] = useState<Record<string, BlockedDayDetail[]>>({});
  const [openBlockedInfo, setOpenBlockedInfo] = useState<string | null>(null);
  const [blockingDay, setBlockingDay] = useState<string | null>(null);
  const [blockPreview, setBlockPreview] = useState<BlockDayPreview | null>(null);
  const [blockReason, setBlockReason] = useState("bloqueado por el prestador");
  const [blockLoading, setBlockLoading] = useState(false);
  const [blockError, setBlockError] = useState<string | null>(null);
  const [blockMode, setBlockMode] = useState<"day" | "range">("day");
  const [blockTab, setBlockTab] = useState<"create" | "existing">("create");
  const [rangeStart, setRangeStart] = useState<string>("09:00");
  const [rangeEnd, setRangeEnd] = useState<string>("10:00");

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [showForm, setShowForm] = useState(false);

  const [form, setForm] = useState<AppointmentCreatePayload>({
    catalogServiceId: 0,
    employeeId: undefined,
    date: "",
    startTime: "09:00:00",
    clientName: "",
    clientEmail: "",
    clientPhone: "",
    internalNote: "",
  });
  const [assignedTo, setAssignedTo] = useState<string>("");
  const [touched, setTouched] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [availableSlots, setAvailableSlots] = useState<string[]>([]);
  const [loadingSlots, setLoadingSlots] = useState(false);
  const [activeDays, setActiveDays] = useState<number[]>([]);
  const [selectedEmployeeId, setSelectedEmployeeId] = useState<string | null>("all");

  const hasEmployees = user?.hasEmployees ?? false;
  const weekEnd = addDays(weekStart, 6);
  const weekDays = Array.from({ length: 7 }, (_, i) => addDays(weekStart, i));

  // -------------------------------------------------------------------------
  // Carga de empleados
  // -------------------------------------------------------------------------

  const loadEmployeesWithAssignments = useCallback(async () => {
    if (!hasEmployees) {
      setEmployees([]);
      setEmployeeServiceIds({});
      setEmployeeAvailability({});
      return;
    }

    const res = await employeesApi.list();
    const activeEmployees = res.filter((e) => e.active);
    setEmployees(activeEmployees);

    const assignments = await Promise.all(
      activeEmployees.map(async (employee) => {
        const assignedServices = await employeesApi.assignedServices(employee.id);
        return [String(employee.id), assignedServices.map((service) => String(service.id))] as const;
      }),
    );

    const availabilityEntries = await Promise.all(
      activeEmployees.map(async (employee) => {
        const availability = await employeesApi.availability(employee.id);
        return [employee.id, availability] as const;
      }),
    );

    setEmployeeServiceIds(Object.fromEntries(assignments));
    setEmployeeAvailability(Object.fromEntries(availabilityEntries));
  }, [hasEmployees]);

  useEffect(() => {
    servicesApi
      .list()
      .then((res) => setServices(res.filter((s) => s.active)))
      .catch(() => setServices([]));
  }, []);

  useEffect(() => {
    loadEmployeesWithAssignments().catch(() => {
      setEmployees([]);
      setEmployeeServiceIds({});
      setEmployeeAvailability({});
    });
  }, [loadEmployeesWithAssignments]);

  useEffect(() => {
    const handleEmployeeSync = (e: StorageEvent) => {
      if (e.key === LS_EMPLOYEES_SYNC) {
        loadEmployeesWithAssignments().catch(() => {
          setEmployees([]);
          setEmployeeServiceIds({});
          setEmployeeAvailability({});
        });
      }
    };
    const handleVisibilityChange = () => {
      if (document.visibilityState === "visible") {
        loadEmployeesWithAssignments().catch(() => {});
      }
    };
    window.addEventListener("storage", handleEmployeeSync);
    document.addEventListener("visibilitychange", handleVisibilityChange);
    return () => {
      window.removeEventListener("storage", handleEmployeeSync);
      document.removeEventListener("visibilitychange", handleVisibilityChange);
    };
  }, [loadEmployeesWithAssignments]);

  const employeeColorMap = new Map<number | null, number>();
  employeeColorMap.set(null, 0);
  employees.forEach((e, i) => {
    employeeColorMap.set(Number(e.id), (i + 1) % BLOCK_COLORS.length);
  });

  // -------------------------------------------------------------------------
  // Carga de turnos + días bloqueados (juntos para la semana visible)
  // -------------------------------------------------------------------------

  const loadWeekData = useCallback(() => {
    setLoading(true);
    setError(null);
    const from = toDateString(weekStart);
    const to = toDateString(weekEnd);
    let empId: number | null = null;
    if (selectedEmployeeFilter !== "todos" && selectedEmployeeFilter !== "prestador") {
      const parsed = Number(selectedEmployeeFilter);
      if (Number.isFinite(parsed)) empId = parsed;
    }
    Promise.all([
      appointmentsApi.getByRange(from, to),
      appointmentsApi.getBlockedDays(from, to, empId),
      appointmentsApi.getBlockedDayDetails(from, to),
      appointmentsApi.getBlockedTimeRanges(from, to, null),
    ])
      .then(([appts, blocked, details, ranges]) => {
        setAppointments(appts);
        setBlockedDays(new Set(blocked));
        const byDate: Record<string, BlockedDayDetail[]> = {};
        for (const d of details) {
          if (!byDate[d.date]) byDate[d.date] = [];
          byDate[d.date].push(d);
        }
        setBlockedDetailsByDate(byDate);
        const rangesByDate: Record<string, BlockedTimeRange[]> = {};
        for (const r of ranges) {
          if (!rangesByDate[r.date]) rangesByDate[r.date] = [];
          rangesByDate[r.date].push(r);
        }
        setBlockedRangesByDate(rangesByDate);
      })
      .catch(() => setError("Error al cargar los turnos."))
      .finally(() => setLoading(false));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [weekStart, selectedEmployeeFilter]);

  useEffect(() => {
    loadWeekData();
  }, [loadWeekData]);

  useEffect(() => {
    if (!blockingDay || blockTab !== "existing") return;
    const day = blockedDetailsByDate[blockingDay] ?? [];
    const ranges = blockedRangesByDate[blockingDay] ?? [];
    if (day.length === 0 && ranges.length === 0) {
      setBlockTab("create");
    }
  }, [blockingDay, blockTab, blockedDetailsByDate, blockedRangesByDate]);

  useEffect(() => {
    if (!openBlockedInfo) return;
    const close = () => setOpenBlockedInfo(null);
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") close();
    };
    document.addEventListener("click", close);
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("click", close);
      document.removeEventListener("keydown", onKey);
    };
  }, [openBlockedInfo]);

  // -------------------------------------------------------------------------
  // Slots disponibles
  // -------------------------------------------------------------------------

  useEffect(() => {
    if (!form.catalogServiceId) {
      setActiveDays([]);
      return;
    }
    scheduleApi
      .getByService(String(form.catalogServiceId))
      .then((configs) => {
        const days = configs.filter((c) => c.active).map((c) => (c.dayOfWeek === 7 ? 0 : c.dayOfWeek));
        setActiveDays(days);
      })
      .catch(() => setActiveDays([]));
  }, [form.catalogServiceId]);

  useEffect(() => {
    if (!form.catalogServiceId || !form.date) {
      setAvailableSlots([]);
      return;
    }

    if (hasEmployees && !assignedTo) {
      const selectedDay = new Date(form.date + "T00:00:00").getDay() || 7;
      const hasAvailableEmployee = employees.some((employee) => {
        const employeeId = String(employee.id);
        const isAssignedToService = employeeServiceIds[employeeId]?.includes(String(form.catalogServiceId));
        const isAvailableThatDay = employeeAvailability[employeeId]?.some(
          (config) => config.dayOfWeek === selectedDay && config.active,
        );
        return isAssignedToService && isAvailableThatDay;
      });

      if (!hasAvailableEmployee) {
        setAvailableSlots([]);
        return;
      }
    }

    setLoadingSlots(true);
    const employeeId = assignedTo ? Number(assignedTo) : undefined;
    const params = new URLSearchParams({
      serviceId: String(form.catalogServiceId),
      date: form.date,
      ...(employeeId ? { employeeId: String(employeeId) } : {}),
    });
    appointmentsApi
      .getAvailableSlots(params.toString())
      .then((slots) => {
        setAvailableSlots(slots);
        if (slots.length > 0) {
          setForm((f) => ({ ...f, startTime: slots[0] + ":00" }));
        }
      })
      .catch(() => setAvailableSlots([]))
      .finally(() => setLoadingSlots(false));
  }, [assignedTo, employeeAvailability, employeeServiceIds, employees, form.catalogServiceId, form.date, hasEmployees]);

  // -------------------------------------------------------------------------
  // Form handlers
  // -------------------------------------------------------------------------

  const handleFormChange = (field: keyof AppointmentCreatePayload, value: string | number | undefined) => {
    setForm((prev) => ({ ...prev, [field]: value }));
  };

  const handleServiceChange = (serviceId: number) => {
    setAssignedTo("");
    setForm((prev) => ({
      ...prev,
      catalogServiceId: serviceId,
      employeeId: undefined,
      date: "",
      startTime: "09:00:00",
    }));
  };

  const isDateDisabled = (d: Date) => {
    if (d < TODAY) return true;
    // Deshabilitar fechas bloqueadas en el datepicker del formulario
    if (blockedDays.has(toDateString(d))) return true;
    if (!form.catalogServiceId) return false;

    const jsDay = d.getDay();

    if (assignedTo) {
      const availability = employeeAvailability[assignedTo];
      if (!availability) return !activeDays.includes(jsDay);
      const backendDay = jsDay === 0 ? 7 : jsDay;
      const config = availability.find((c) => c.dayOfWeek === backendDay);
      return !config?.active;
    }

    if (activeDays.length > 0) {
      return !activeDays.includes(jsDay);
    }
    return false;
  };

  const handleCancel = async () => {
    if (!selectedAppt) return;
    setCancelling(true);
    try {
      await appointmentsApi.cancel(selectedAppt.id);
      setSelectedAppt(null);
      setCancelConfirm(false);
      setAppointments((prev) => prev.filter((a) => a.id !== selectedAppt.id));
    } catch {
      alert("No se pudo cancelar el turno.");
    } finally {
      setCancelling(false);
    }
  };

  // -------------------------------------------------------------------------
  // Bloqueo / desbloqueo de días
  // -------------------------------------------------------------------------

  const handleOpenBlockDay = async (dayStr: string) => {
    setBlockingDay(dayStr);
    setBlockPreview(null);
    setBlockError(null);
    setBlockReason("bloqueado por el prestador");
    setBlockLoading(true);
    try {
      const preview = await appointmentsApi.previewBlockDay(dayStr);
      setBlockPreview(preview);
    } catch {
      setBlockError("Error al consultar los turnos afectados.");
    } finally {
      setBlockLoading(false);
    }
  };

  const handleCloseBlockDay = () => {
    setBlockingDay(null);
    setBlockPreview(null);
    setBlockError(null);
    setSelectedEmployeeId("all");
    setBlockMode("day");
    setBlockTab("create");
    setRangeStart("09:00");
    setRangeEnd("10:00");
  };

  const refetchBlockPreview = useCallback(async () => {
    if (!blockingDay) return;
    const empId = selectedEmployeeId === "all" || selectedEmployeeId == null ? null : Number(selectedEmployeeId);
    try {
      const preview = await appointmentsApi.previewBlockDay(blockingDay, empId);
      setBlockPreview(preview);
    } catch {
      setBlockPreview((cur) => cur);
    }
  }, [blockingDay, selectedEmployeeId]);

  const handleConfirmBlockTimeRange = async () => {
    if (!blockingDay) return;
    setBlockError(null);

    if (rangeEnd <= rangeStart) {
      setBlockError("La hora de fin debe ser posterior a la hora de inicio.");
      return;
    }

    const empId = selectedEmployeeId === "all" || selectedEmployeeId == null ? null : Number(selectedEmployeeId);
    setBlockLoading(true);
    try {
      await appointmentsApi.createBlockedTimeRange({
        date: blockingDay,
        startTime: rangeStart,
        endTime: rangeEnd,
        reason: blockReason || undefined,
        employeeId: empId,
      });
      loadWeekData();
    } catch (err) {
      setBlockError(err instanceof Error ? err.message : "Error al crear el bloqueo.");
    } finally {
      setBlockLoading(false);
    }
  };

  const handleDeleteBlockedTimeRange = async (id: number) => {
    setBlockError(null);
    try {
      await appointmentsApi.deleteBlockedTimeRange(id);
      loadWeekData();
      await refetchBlockPreview();
    } catch (err) {
      setBlockError(err instanceof Error ? err.message : "Error al eliminar el bloqueo.");
    }
  };

  const handleDeleteDayBlock = async (employeeId: number | null) => {
    if (!blockingDay) return;
    setBlockError(null);
    try {
      await appointmentsApi.unblockDay(blockingDay, employeeId);
      loadWeekData();
      await refetchBlockPreview();
    } catch (err) {
      setBlockError(err instanceof Error ? err.message : "Error al eliminar el bloqueo de día.");
    }
  };

  const handleConfirmBlockDay = async (cancelExisting: boolean = false) => {
    if (!blockingDay) return;

    setBlockLoading(true);

    const empId = selectedEmployeeId === "all" || selectedEmployeeId == null ? null : Number(selectedEmployeeId);

    try {
      await appointmentsApi.blockDay(
        {
          date: blockingDay,
          reason: blockReason,
          employeeId: empId,
        },
        cancelExisting,
      );

      setBlockPreview(null);
      setBlockReason("");
      handleCloseBlockDay();
      loadWeekData();
    } catch {
      setBlockPreview(null);
      setBlockError("Hubo un error. Los datos se han actualizado, intentá de nuevo.");
    } finally {
      setBlockLoading(false);
    }
  };

  const handleUnblockDay = async () => {
    if (!blockingDay) return;
    setBlockError(null);
    try {
      const empId = selectedEmployeeId === "all" || selectedEmployeeId == null ? null : Number(selectedEmployeeId);
      await appointmentsApi.unblockDay(blockingDay, empId);
      loadWeekData();
      await refetchBlockPreview();
    } catch (err) {
      setBlockError(err instanceof Error ? err.message : "Error al desbloquear el día.");
    }
  };

  const handleSubmit = async () => {
    setTouched(true);
    setFormError(null);

    if (!form.catalogServiceId) return setFormError("Completá los campos obligatorios.");
    if (!form.clientName.trim()) return setFormError("Completá los campos obligatorios.");
    if (!form.clientEmail && !form.clientPhone) return setFormError("Completá los campos obligatorios.");
    if (availableSlots.length === 0) return setFormError("No hay horarios disponibles para este día.");

    const payload: AppointmentCreatePayload = {
      ...form,
      startTime: form.startTime.length === 5 ? form.startTime + ":00" : form.startTime,
      employeeId: hasEmployees ? form.employeeId : undefined,
      clientEmail: form.clientEmail || undefined,
      clientPhone: form.clientPhone || undefined,
      internalNote: form.internalNote || undefined,
    };

    setSaving(true);
    try {
      await appointmentsApi.create(payload);
      appointmentsApi.getByRange(toDateString(weekStart), toDateString(weekEnd)).then(setAppointments);
      setShowForm(false);
      setAssignedTo("");
      setTouched(false);
      setForm({
        catalogServiceId: 0,
        employeeId: undefined,
        date: "",
        startTime: "09:00:00",
        clientName: "",
        clientEmail: "",
        clientPhone: "",
        internalNote: "",
      });
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : "Error al crear el turno.";
      setFormError(msg);
    } finally {
      setSaving(false);
    }
  };

  // -------------------------------------------------------------------------
  // Helpers de render
  // -------------------------------------------------------------------------

  const filteredAppointments =
    selectedEmployeeFilter === "todos"
      ? appointments
      : selectedEmployeeFilter === "prestador"
        ? appointments.filter((a) => !a.employeeId)
        : appointments.filter((a) => String(a.employeeId) === selectedEmployeeFilter);

  const appointmentsByDay = (dayStr: string) => filteredAppointments.filter((a) => a.date === dayStr);

  const isToday = (d: Date) => toDateString(d) === toDateString(TODAY);

  const selectedServiceId = form.catalogServiceId ? String(form.catalogServiceId) : "";
  const selectedDayOfWeek = form.date ? new Date(form.date + "T00:00:00").getDay() || 7 : null;
  const employeesForSelectedService = selectedServiceId
    ? employees.filter((employee) => {
        if (!employeeServiceIds[String(employee.id)]?.includes(selectedServiceId)) return false;
        if (!selectedDayOfWeek) return true;
        return employeeAvailability[String(employee.id)]?.some(
          (config) => config.dayOfWeek === selectedDayOfWeek && config.active,
        );
      })
    : [];

  useEffect(() => {
    setBlockPreview(null);
    setBlockError(null);

    if (blockingDay) {
      const loadPreview = async () => {
        setBlockLoading(true);
        try {
          const employeeId = selectedEmployeeId === "all" || !selectedEmployeeId ? null : Number(selectedEmployeeId);
          const data = await appointmentsApi.previewBlockDay(blockingDay, employeeId);
          setBlockPreview(data);
        } catch {
          setBlockError("Error al obtener la información actualizada.");
        } finally {
          setBlockLoading(false);
        }
      };
      loadPreview();
    }
  }, [blockingDay, selectedEmployeeId]);

  useEffect(() => {
    if (!assignedTo || !selectedServiceId) return;
    if (employeesForSelectedService.some((employee) => String(employee.id) === assignedTo)) return;
    setAssignedTo("");
    setForm((prev) => ({ ...prev, employeeId: undefined }));
  }, [assignedTo, employeesForSelectedService, selectedServiceId]);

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

  let minHour = 7;
  let maxHour = 19;

  filteredAppointments.forEach((appt) => {
    const startH = parseInt(appt.startTime.split(":")[0], 10);
    const endH = parseInt(appt.endTime.split(":")[0], 10);
    const endM = parseInt(appt.endTime.split(":")[1], 10);

    if (startH < minHour) minHour = startH;
    const roundedEndH = endM > 0 ? endH + 1 : endH;
    if (roundedEndH > maxHour) maxHour = roundedEndH;
  });

  const dynamicHours = Array.from({ length: maxHour - minHour + 1 }, (_, i) => i + minHour);
  const gridStartMin = minHour * 60;
  // -------------------------------------------------------------------------
  // Render
  // -------------------------------------------------------------------------

  return (
    <div className="container-fluid p-0">
      {/* Header */}
      <div className="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
        <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-0">
          Agenda
        </h1>
        <button className="btn-teal" style={{ whiteSpace: "nowrap" }} onClick={() => setShowForm(true)}>
          + Nuevo turno
        </button>
      </div>

      {/* Week navigator + employee filter */}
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
        <button className="btn btn-outline-secondary btn-sm" onClick={() => setWeekStart(getWeekStart(TODAY))}>
          Hoy
        </button>

        {hasEmployees && (
          <div className="d-flex gap-1 flex-wrap">
            <button
              style={chipStyle(selectedEmployeeFilter === "todos")}
              onClick={() => setSelectedEmployeeFilter("todos")}
            >
              Todos
            </button>
            <button
              style={chipStyle(selectedEmployeeFilter === "prestador")}
              onClick={() => setSelectedEmployeeFilter("prestador")}
            >
              Sin empleado
            </button>
            {employees.map((e) => (
              <button
                key={e.id}
                style={chipStyle(selectedEmployeeFilter === String(e.id))}
                onClick={() => setSelectedEmployeeFilter(String(e.id))}
              >
                {e.providerProfile ? `${e.name} (yo)` : e.name}
              </button>
            ))}
          </div>
        )}
      </div>

      {error && <Alert variant="danger">{error}</Alert>}

      {/* Calendar */}
      <div style={{ overflowX: "auto" }}>
        <div style={{ minWidth: 700 }}>
          {/* Day headers */}
          <div
            style={{ display: "grid", gridTemplateColumns: "52px repeat(7, 1fr)", borderBottom: "2px solid #e5e7eb" }}
          >
            <div />
            {weekDays.map((d, i) => {
              const { dow, num } = formatDayHeader(d);
              const today = isToday(d);
              const dayStr = toDateString(d);
              const isBlocked = blockedDays.has(dayStr);
              const isFutureOrToday = d >= TODAY;
              const partialBlocks = (blockedDetailsByDate[dayStr] ?? []).filter((b) => b.employeeId != null);
              const hasPartialBlocks = !isBlocked && partialBlocks.length > 0;
              return (
                <div
                  key={i}
                  style={{
                    textAlign: "center",
                    padding: "8px 0",
                    position: "relative",
                    background: isBlocked
                      ? "repeating-linear-gradient(135deg, transparent, transparent 4px, rgba(220,53,69,.07) 4px, rgba(220,53,69,.07) 8px)"
                      : undefined,
                    borderRadius: 4,
                  }}
                >
                  <div
                    style={{
                      fontSize: 11,
                      fontWeight: 500,
                      color: isBlocked ? "#dc3545" : "var(--gray-400)",
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "center",
                      gap: 3,
                    }}
                  >
                    {dow}
                  </div>
                  <div
                    style={{
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "center",
                      gap: 4,
                      margin: "2px auto 0",
                    }}
                  >
                    <div
                      style={{
                        fontSize: 18,
                        fontWeight: 700,
                        color: today ? "#fff" : "var(--navy-900)",
                        background: today ? "var(--teal-500, #14b8a6)" : "transparent",
                        borderRadius: "50%",
                        width: 32,
                        height: 32,
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                      }}
                    >
                      {num}
                    </div>
                    {hasPartialBlocks && (
                      <div style={{ position: "relative" }}>
                        <button
                          type="button"
                          title={`${partialBlocks.length} empleado${partialBlocks.length > 1 ? "s" : ""} bloqueado${partialBlocks.length > 1 ? "s" : ""} este día`}
                          onClick={(e) => {
                            e.stopPropagation();
                            setOpenBlockedInfo((cur) => (cur === dayStr ? null : dayStr));
                          }}
                          style={{
                            background: "none",
                            border: "none",
                            cursor: "pointer",
                            padding: 0,
                            fontSize: 14,
                            lineHeight: 1,
                            color: "#f59e0b",
                          }}
                          aria-label="Ver empleados bloqueados"
                        >
                          ⚠️
                        </button>
                        {openBlockedInfo === dayStr && (
                          <div
                            onClick={(e) => e.stopPropagation()}
                            style={{
                              position: "absolute",
                              top: "calc(100% + 6px)",
                              left: "50%",
                              transform: "translateX(-50%)",
                              background: "#fff",
                              border: "1px solid #e5e7eb",
                              borderRadius: 6,
                              boxShadow: "0 4px 12px rgba(0,0,0,.1)",
                              padding: "8px 10px",
                              zIndex: 30,
                              minWidth: 160,
                              textAlign: "left",
                            }}
                          >
                            <div style={{ fontSize: 11, fontWeight: 600, color: "var(--gray-600)", marginBottom: 4 }}>
                              Empleados bloqueados
                            </div>
                            <ul style={{ listStyle: "none", padding: 0, margin: 0, fontSize: 12 }}>
                              {partialBlocks.map((b) => (
                                <li
                                  key={b.employeeId}
                                  style={{ display: "flex", alignItems: "center", gap: 4, padding: "2px 0" }}
                                >
                                  <span>🔒</span>
                                  <span>{b.employeeName}</span>
                                </li>
                              ))}
                            </ul>
                          </div>
                        )}
                      </div>
                    )}
                  </div>
                  {isFutureOrToday && !isBlocked && (
                    <button
                      title="Bloquear este día"
                      onClick={() => handleOpenBlockDay(dayStr)}
                      onMouseEnter={(e) => {
                        e.currentTarget.style.background = "#f1f3f5";
                        e.currentTarget.style.borderColor = "#adb5bd";
                      }}
                      onMouseLeave={(e) => {
                        e.currentTarget.style.background = "#fff";
                        e.currentTarget.style.borderColor = "#dee2e6";
                      }}
                      style={{
                        position: "absolute",
                        top: 4,
                        right: 4,
                        background: "#fff",
                        border: "1px solid #dee2e6",
                        borderRadius: 4,
                        cursor: "pointer",
                        fontSize: 11,
                        padding: "1px 5px",
                        lineHeight: 1.2,
                        transition: "background-color .15s, border-color .15s",
                      }}
                    >
                      🚫
                    </button>
                  )}
                  {isFutureOrToday && isBlocked && (
                    <button
                      title="Desbloquear día"
                      onClick={() => handleOpenBlockDay(dayStr)}
                      onMouseEnter={(e) => {
                        e.currentTarget.style.background = "#dc3545";
                        e.currentTarget.style.color = "#fff";
                      }}
                      onMouseLeave={(e) => {
                        e.currentTarget.style.background = "#fff";
                        e.currentTarget.style.color = "#dc3545";
                      }}
                      style={{
                        position: "absolute",
                        top: 4,
                        right: 4,
                        background: "#fff",
                        border: "1px solid #dc3545",
                        color: "#dc3545",
                        borderRadius: 4,
                        cursor: "pointer",
                        fontSize: 10,
                        padding: "2px 6px",
                        lineHeight: 1.2,
                        fontWeight: 600,
                        whiteSpace: "nowrap",
                        transition: "background-color .15s, color .15s",
                      }}
                    >
                      Desbloquear
                    </button>
                  )}
                </div>
              );
            })}
          </div>

          {/* Time grid */}
          {loading ? (
            <div className="text-center p-4" style={{ color: "var(--gray-400)" }}>
              Cargando turnos...
            </div>
          ) : (
            <div style={{ display: "grid", gridTemplateColumns: "52px repeat(7, 1fr)" }}>
              {/* Hour labels */}
              <div>
                {dynamicHours.map((h) => (
                  <div
                    key={h}
                    style={{
                      height: HOUR_HEIGHT,
                      display: "flex",
                      alignItems: "flex-start",
                      justifyContent: "flex-end",
                      paddingRight: 8,
                      paddingTop: 2,
                    }}
                  >
                    <span style={{ fontSize: 11, color: "var(--gray-400)" }}>{h}:00</span>
                  </div>
                ))}
              </div>

              {/* Day columns */}
              {weekDays.map((d, di) => {
                const dayStr = toDateString(d);
                const dayAppts = appointmentsByDay(dayStr);
                const isBlocked = blockedDays.has(dayStr);

                return (
                  <div
                    key={di}
                    style={{
                      borderLeft: "1px solid #e5e7eb",
                      position: "relative",
                      // Si está bloqueado, podrías cambiar el fondo general de la columna
                      backgroundColor: isBlocked ? "#fafafa" : "transparent",
                    }}
                  >
                    {dynamicHours.map((h) => (
                      <div key={h} style={{ height: HOUR_HEIGHT, borderTop: "1px solid #e5e7eb" }} />
                    ))}

                    {/* 1. Overlay visual: Movido para que esté detrás de los turnos pero sobre la grilla */}
                    {isBlocked && (
                      <div
                        style={{
                          position: "absolute",
                          inset: 0,
                          zIndex: 1, // Por encima de la grilla de horas
                          pointerEvents: "none",
                          background:
                            "repeating-linear-gradient(135deg, transparent, transparent 10px, rgba(0,0,0,.03) 10px, rgba(0,0,0,.03) 20px)",
                        }}
                      />
                    )}

                    {(() => {
                      const allRanges = blockedRangesByDate[dayStr] ?? [];
                      const dayBlocks = blockedDetailsByDate[dayStr] ?? [];
                      const hasGlobalDayBlock = dayBlocks.some((b) => b.employeeId == null);
                      const employeesWithDayBlock = new Set(
                        dayBlocks.filter((b) => b.employeeId != null).map((b) => b.employeeId),
                      );
                      const globals = allRanges.filter((r) => r.employeeId == null);
                      const ranges = hasGlobalDayBlock
                        ? []
                        : allRanges.filter((r) => {
                            if (r.employeeId != null && employeesWithDayBlock.has(r.employeeId)) return false;
                            if (r.employeeId == null) return true;
                            const covered = globals.some(
                              (g) =>
                                timeToMinutes(g.startTime) <= timeToMinutes(r.startTime) &&
                                timeToMinutes(g.endTime) >= timeToMinutes(r.endTime),
                            );
                            return !covered;
                          });
                      const rangeLayout = computeLayout(ranges);
                      return ranges.map((r) => {
                        const topMin = timeToMinutes("07:00");
                        const startMin = timeToMinutes(r.startTime);
                        const endMin = timeToMinutes(r.endTime);
                        const top = ((startMin - topMin) / 60) * HOUR_HEIGHT;
                        const height = Math.max(((endMin - startMin) / 60) * HOUR_HEIGHT, 16);
                        const label = r.employeeName ?? "Todo el local";
                        const { col, totalCols } = rangeLayout.get(r.id) ?? { col: 0, totalCols: 1 };
                        const colWidth = 100 / totalCols;
                        return (
                          <div
                            key={r.id}
                            title={`Bloqueado ${r.startTime}–${r.endTime}${r.employeeName ? ` · ${r.employeeName}` : " · Todo el local"}${r.reason ? ` · ${r.reason}` : ""}`}
                            style={{
                              position: "absolute",
                              top,
                              height,
                              left: `${col * colWidth}%`,
                              width: `${colWidth}%`,
                              zIndex: 1,
                              background:
                                "repeating-linear-gradient(135deg, rgba(107,114,128,.18), rgba(107,114,128,.18) 6px, rgba(107,114,128,.08) 6px, rgba(107,114,128,.08) 12px)",
                              borderTop: "1px solid rgba(107,114,128,.35)",
                              borderBottom: "1px solid rgba(107,114,128,.35)",
                              borderLeft: col > 0 ? "1px solid rgba(107,114,128,.35)" : undefined,
                              pointerEvents: "none",
                              overflow: "hidden",
                              padding: "2px 6px",
                              display: "flex",
                              alignItems: "flex-start",
                            }}
                          >
                            {height >= 22 && (
                              <span
                                style={{
                                  fontSize: 10,
                                  lineHeight: 1.2,
                                  fontWeight: 600,
                                  color: "rgba(55,65,81,.85)",
                                  whiteSpace: "nowrap",
                                  overflow: "hidden",
                                  textOverflow: "ellipsis",
                                  display: "block",
                                  maxWidth: "100%",
                                }}
                              >
                                {label}
                              </span>
                            )}
                            <span
                              style={{
                                position: "absolute",
                                top: 2,
                                right: 4,
                                fontSize: 10,
                                opacity: 0.6,
                                lineHeight: 1,
                              }}
                            >
                              🔒
                            </span>
                          </div>
                        );
                      });
                    })()}

                    <div
                      style={{
                        position: "absolute",
                        top: 0,
                        left: 0,
                        right: 0,
                        bottom: 0,
                        zIndex: 2, // Los turnos deben estar por encima del rayado para poder hacer click
                      }}
                    >
                      {(() => {
                        const layout = computeLayout(dayAppts);
                        return dayAppts.map((a) => {
                          const { col, totalCols } = layout.get(a.id) ?? { col: 0, totalCols: 1 };
                          return (
                            <AppointmentBlock
                              key={a.id}
                              appt={a}
                              colorMap={employeeColorMap}
                              col={col}
                              totalCols={totalCols}
                              providerName={user?.nombre ?? ""}
                              onClick={() => setSelectedAppt(a)}
                              gridStartMin={gridStartMin}
                            />
                          );
                        });
                      })()}
                    </div>

                    {/* 2. Feedback visual en el header (Opcional si ya lo pusiste en el componente del header) */}
                    {/* Si quieres un indicador de candado flotando en la columna: */}
                    {isBlocked && (
                      <div
                        style={{
                          position: "absolute",
                          top: 5,
                          right: 5,
                          zIndex: 3,
                          fontSize: "14px",
                          opacity: 0.6,
                        }}
                      >
                        🔒
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {/* ------------------------------------------------------------------ */}
      {/* Popup detalle turno                                                 */}
      {/* ------------------------------------------------------------------ */}
      {selectedAppt && (
        <div
          style={{
            position: "fixed",
            inset: 0,
            background: "rgba(0,0,0,.4)",
            zIndex: 1000,
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
          }}
          onClick={() => {
            setSelectedAppt(null);
            setCancelConfirm(false);
          }}
        >
          <div
            className="card-soft p-4"
            style={{ width: "100%", maxWidth: 380, background: "#fff", borderRadius: 16 }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="d-flex justify-content-between align-items-center mb-3">
              <h5 className="mb-0 fw-bold" style={{ color: "var(--navy-900)" }}>
                {selectedAppt.clientName}
              </h5>
              <button
                onClick={() => {
                  setSelectedAppt(null);
                  setCancelConfirm(false);
                }}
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
            <div style={{ fontSize: 13, color: "var(--gray-600)" }} className="d-flex flex-column gap-2">
              <div>
                🛎️ <b>Servicio:</b> {selectedAppt.serviceName}
              </div>
              <div>
                🕐 <b>Horario:</b> {selectedAppt.startTime.slice(0, 5)} – {selectedAppt.endTime.slice(0, 5)}
              </div>
              <div>
                👤 <b>Empleado:</b> {selectedAppt.employeeName ?? user?.nombre}
              </div>
              {selectedAppt.clientEmail && (
                <div>
                  📧 <b>Email:</b> {selectedAppt.clientEmail}
                </div>
              )}
              {selectedAppt.clientPhone && (
                <div>
                  📱 <b>Teléfono:</b> {selectedAppt.clientPhone}
                </div>
              )}
              {selectedAppt.internalNote && (
                <div>
                  📝 <b>Nota:</b> {selectedAppt.internalNote}
                </div>
              )}
              {selectedAppt.depositRequired && selectedAppt.depositAmount && (
                <div
                  style={{
                    background: "var(--teal-50, #f0fdfa)",
                    border: "1px solid var(--teal-200, #99f6e4)",
                    borderRadius: 8,
                    padding: "8px 12px",
                    marginTop: 4,
                  }}
                >
                  💳 <b>Seña:</b> $
                  {Number(selectedAppt.depositAmount).toLocaleString("es-AR", { minimumFractionDigits: 2 })}{" "}
                  <span style={{ color: "var(--gray-500)" }}>
                    ({selectedAppt.depositRefundable ? "reembolsable" : "no reembolsable"})
                  </span>
                </div>
              )}
              {selectedAppt.createdManually && (
                <div>
                  <span className="chip chip-muted" style={{ fontSize: 11 }}>
                    Turno manual
                  </span>
                </div>
              )}
            </div>
            <div className="mt-3 pt-3" style={{ borderTop: "1px solid var(--gray-100)" }}>
              {cancelConfirm ? (
                <div>
                  <p style={{ fontSize: 13, color: "var(--gray-600)", marginBottom: 8 }}>
                    ¿Confirmás la cancelación del turno de <b>{selectedAppt.clientName}</b>?
                  </p>
                  <div className="d-flex gap-2">
                    <button className="btn btn-danger btn-sm" onClick={handleCancel} disabled={cancelling}>
                      {cancelling ? "Cancelando..." : "Sí, cancelar"}
                    </button>
                    <button
                      className="btn btn-outline-secondary btn-sm"
                      onClick={() => setCancelConfirm(false)}
                      disabled={cancelling}
                    >
                      Volver
                    </button>
                  </div>
                </div>
              ) : (
                (() => {
                  const apptDate = new Date(selectedAppt.date + "T" + selectedAppt.startTime);
                  const isPast = apptDate < new Date();
                  return (
                    <button
                      className="btn btn-outline-danger btn-sm w-100"
                      onClick={() => setCancelConfirm(true)}
                      disabled={isPast}
                      title={isPast ? "No se puede cancelar un turno pasado" : ""}
                    >
                      Cancelar turno
                    </button>
                  );
                })()
              )}
            </div>
          </div>
        </div>
      )}

      {/* ------------------------------------------------------------------ */}
      {/* Modal nuevo turno                                                   */}
      {/* ------------------------------------------------------------------ */}
      {showForm && (
        <div
          style={{
            position: "fixed",
            inset: 0,
            background: "rgba(0,0,0,.4)",
            zIndex: 1000,
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            overflowY: "auto",
            padding: "20px 0",
          }}
        >
          <div
            className="card-soft p-4"
            style={{ width: "100%", maxWidth: 480, background: "#fff", borderRadius: 16, margin: "auto" }}
          >
            <div className="d-flex justify-content-between align-items-center mb-3">
              <h5 className="mb-0 fw-bold" style={{ color: "var(--navy-900)" }}>
                Nuevo turno
              </h5>
              <button
                onClick={() => {
                  setShowForm(false);
                  setTouched(false);
                  setAssignedTo("");
                  setForm({
                    catalogServiceId: 0,
                    employeeId: undefined,
                    date: "",
                    startTime: "09:00:00",
                    clientName: "",
                    clientEmail: "",
                    clientPhone: "",
                    internalNote: "",
                  });
                }}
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

            {formError && (
              <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
                {formError}
              </Alert>
            )}

            <div className="mb-3">
              <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                Servicio *
              </label>
              {services.length === 0 ? (
                <div className="form-control text-muted" style={{ fontSize: 13 }}>
                  No tenés servicios activos creados
                </div>
              ) : (
                <ServicePicker
                  services={services.map((s) => ({
                    id: String(s.id),
                    name: s.name,
                    durationMinutes: s.durationMinutes,
                  }))}
                  value={form.catalogServiceId ? String(form.catalogServiceId) : ""}
                  onChange={(v) => handleServiceChange(Number(v))}
                  isInvalid={touched && !form.catalogServiceId}
                />
              )}
            </div>

            {hasEmployees && (
              <div className="mb-3">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                  Asignar a <span style={{ color: "var(--gray-400)", fontWeight: 400 }}>(opcional)</span>
                </label>
                <EmployeePicker
                  options={[
                    {
                      value: "",
                      label: form.catalogServiceId ? "Cualquier empleado disponible" : "Seleccioná un servicio",
                    },
                    ...employeesForSelectedService.map((e) => ({
                      value: String(e.id),
                      label: e.providerProfile ? `${e.name} (yo)` : e.name,
                    })),
                  ]}
                  value={assignedTo}
                  onChange={(val) => {
                    setAssignedTo(val);
                    if (val !== "") {
                      handleFormChange("employeeId", Number(val));
                    } else {
                      handleFormChange("employeeId", undefined);
                    }
                  }}
                  disabled={!form.catalogServiceId}
                />
                {!!form.catalogServiceId && employeesForSelectedService.length === 0 && (
                  <div style={{ fontSize: 11, color: "var(--gray-400)", marginTop: 2 }}>
                    No hay empleados asignados a este servicio.
                  </div>
                )}
              </div>
            )}

            <div className="row g-2 mb-3">
              <div className="col-6">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                  Fecha *
                </label>
                <DatePicker
                  selected={form.date ? new Date(form.date + "T00:00:00") : null}
                  onChange={(d: Date | null) => {
                    if (d) handleFormChange("date", toDateString(d));
                  }}
                  filterDate={(d) => !isDateDisabled(d)}
                  minDate={TODAY}
                  dateFormat="dd/MM/yyyy"
                  className={`form-control ${touched && !form.date ? "is-invalid" : ""}`}
                  placeholderText="Seleccioná una fecha"
                  onKeyDown={(e) => e.preventDefault()}
                  autoComplete="new-password"
                  disabled={!form.catalogServiceId}
                />
                {!form.catalogServiceId && (
                  <div style={{ fontSize: 11, color: "var(--gray-400)", marginTop: 2 }}>Seleccioná un servicio</div>
                )}
              </div>
              <div className="col-6">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                  Horario *
                </label>
                {loadingSlots ? (
                  <div className="form-control text-muted" style={{ fontSize: 13 }}>
                    Cargando slots...
                  </div>
                ) : availableSlots.length > 0 ? (
                  <SlotPicker
                    slots={availableSlots}
                    value={form.startTime.slice(0, 5)}
                    onChange={(s) => handleFormChange("startTime", s + ":00")}
                  />
                ) : form.catalogServiceId ? (
                  hasEmployees && !assignedTo && !form.date ? (
                    <div className="form-control text-muted" style={{ fontSize: 12 }}>
                      Seleccioná una fecha
                    </div>
                  ) : !form.date ? (
                    <div className="form-control text-muted" style={{ fontSize: 12 }}>
                      Seleccioná una fecha
                    </div>
                  ) : (
                    <div className={`form-control ${touched ? "is-invalid" : "text-danger"}`} style={{ fontSize: 12 }}>
                      Sin horarios disponibles
                    </div>
                  )
                ) : (
                  <div className="form-control text-muted" style={{ fontSize: 12 }}>
                    Seleccioná un servicio
                  </div>
                )}
              </div>
            </div>

            <div className="mb-3">
              <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                Nombre del cliente *
              </label>
              <input
                type="text"
                className={`form-control ${touched && !form.clientName.trim() ? "is-invalid" : ""}`}
                placeholder="Ej: Juan Pérez"
                value={form.clientName}
                autoComplete="new-password"
                onChange={(e) => handleFormChange("clientName", e.target.value)}
              />
            </div>

            <div className="row g-2 mb-3">
              <div className="col-6">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                  Email *
                </label>
                <input
                  type="email"
                  className={`form-control ${touched && !form.clientEmail && !form.clientPhone ? "is-invalid" : ""}`}
                  placeholder="cliente@mail.com"
                  value={form.clientEmail}
                  autoComplete="new-password"
                  onChange={(e) => handleFormChange("clientEmail", e.target.value)}
                />
              </div>
              <div className="col-6">
                <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                  Teléfono *
                </label>
                <input
                  type="tel"
                  className={`form-control ${touched && !form.clientEmail && !form.clientPhone ? "is-invalid" : ""}`}
                  placeholder="11 1234-5678"
                  value={form.clientPhone}
                  autoComplete="new-password"
                  onChange={(e) => handleFormChange("clientPhone", e.target.value)}
                />
              </div>
            </div>

            <div className="mb-4">
              <label className="form-label fw-medium" style={{ fontSize: 12 }}>
                Nota interna (opcional)
              </label>
              <textarea
                className="form-control"
                rows={2}
                placeholder="Ej: cliente sin teléfono, pago en efectivo..."
                value={form.internalNote}
                autoComplete="off"
                onChange={(e) => handleFormChange("internalNote", e.target.value)}
              />
            </div>

            {(() => {
              const selectedService = services.find((s) => String(s.id) === String(form.catalogServiceId));
              if (!selectedService?.depositRequired || !selectedService.depositAmount) return null;
              return (
                <div
                  style={{
                    background: "var(--teal-50, #f0fdfa)",
                    border: "1px solid var(--teal-200, #99f6e4)",
                    borderRadius: 8,
                    padding: "10px 14px",
                    marginBottom: 16,
                    fontSize: 13,
                  }}
                >
                  💳{" "}
                  <b>
                    Este servicio requiere una seña de $
                    {Number(selectedService.depositAmount).toLocaleString("es-AR", { minimumFractionDigits: 2 })}
                  </b>{" "}
                  <span style={{ color: "var(--gray-500)" }}>
                    ({selectedService.depositRefundable ? "reembolsable" : "no reembolsable"})
                  </span>
                </div>
              );
            })()}

            <div className="d-flex justify-content-end gap-2">
              <button
                className="btn btn-outline-secondary"
                onClick={() => {
                  setShowForm(false);
                  setAssignedTo("");
                  setTouched(false);
                  setForm({
                    catalogServiceId: 0,
                    employeeId: undefined,
                    date: "",
                    startTime: "09:00:00",
                    clientName: "",
                    clientEmail: "",
                    clientPhone: "",
                    internalNote: "",
                  });
                }}
                disabled={saving}
              >
                Cancelar
              </button>
              <button className="btn-teal" onClick={handleSubmit} disabled={saving}>
                {saving ? "Guardando..." : "Guardar turno"}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Modal bloquear / desbloquear día */}
      {blockingDay && (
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
          onClick={handleCloseBlockDay}
        >
          <div
            className="card-soft p-4"
            style={{ width: "100%", maxWidth: 440, background: "#fff", borderRadius: 16 }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="d-flex justify-content-between align-items-center mb-3">
              <h5 className="mb-0 fw-bold" style={{ color: "var(--navy-900)" }}>
                {blockPreview?.alreadyBlocked ? "🔓 " : "🔒 "}
                {new Date(blockingDay + "T12:00:00").toLocaleDateString("es-AR", {
                  weekday: "long",
                  day: "numeric",
                  month: "long",
                })}
              </h5>
              <button
                onClick={handleCloseBlockDay}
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

            {blockError && (
              <div className="alert alert-danger py-2" style={{ fontSize: 13 }}>
                {blockError}
              </div>
            )}

            {(() => {
              const dayBlocks = blockingDay ? (blockedDetailsByDate[blockingDay] ?? []) : [];
              const ranges = blockingDay ? (blockedRangesByDate[blockingDay] ?? []) : [];
              const totalExisting = dayBlocks.length + ranges.length;
              return (
                <div className="d-flex gap-2 mb-3" role="tablist" aria-label="Vista del modal">
                  <button
                    type="button"
                    role="tab"
                    aria-selected={blockTab === "create"}
                    className={`btn btn-sm flex-fill ${blockTab === "create" ? "btn-teal" : "btn-outline-secondary"}`}
                    onClick={() => setBlockTab("create")}
                    disabled={blockLoading}
                  >
                    Crear bloqueo
                  </button>
                  <button
                    type="button"
                    role="tab"
                    aria-selected={blockTab === "existing"}
                    className={`btn btn-sm flex-fill ${blockTab === "existing" ? "btn-teal" : "btn-outline-secondary"}`}
                    onClick={() => totalExisting > 0 && setBlockTab("existing")}
                    disabled={blockLoading || totalExisting === 0}
                    title={totalExisting === 0 ? "No hay bloqueos en este día" : undefined}
                    style={totalExisting === 0 ? { opacity: 0.5, cursor: "not-allowed" } : undefined}
                  >
                    Bloqueos existentes{totalExisting > 0 ? ` (${totalExisting})` : ""}
                  </button>
                </div>
              );
            })()}

            {blockTab === "existing" ? (
              (() => {
                const dayBlocks = blockingDay ? (blockedDetailsByDate[blockingDay] ?? []) : [];
                const ranges = blockingDay ? (blockedRangesByDate[blockingDay] ?? []) : [];
                if (dayBlocks.length === 0 && ranges.length === 0) {
                  return null;
                }
                return (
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
                                <span style={{ color: "var(--gray-500)" }}>
                                  · {b.employeeName ?? "Todo el local"}
                                </span>
                                {b.reason && (
                                  <div style={{ fontSize: 12, color: "var(--gray-500)" }}>{b.reason}</div>
                                )}
                              </div>
                              <button
                                className="btn btn-sm btn-outline-danger"
                                onClick={() => handleDeleteDayBlock(b.employeeId)}
                                disabled={blockLoading}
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
                                <span style={{ color: "var(--gray-500)" }}>
                                  · {r.employeeName ?? "Todo el local"}
                                </span>
                                {r.reason && (
                                  <div style={{ fontSize: 12, color: "var(--gray-500)" }}>{r.reason}</div>
                                )}
                              </div>
                              <button
                                className="btn btn-sm btn-outline-danger"
                                onClick={() => handleDeleteBlockedTimeRange(r.id)}
                                disabled={blockLoading}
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
                      <button className="btn btn-outline-secondary btn-sm" onClick={handleCloseBlockDay}>
                        Cerrar
                      </button>
                    </div>
                  </>
                );
              })()
            ) : (
              <>
                {/* --- Selector de Empleado --- */}
                <div className="mb-3">
                  <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                    ¿A quién afecta el bloqueo?
                  </label>
                  <select
                    className="form-select form-select-sm"
                    value={selectedEmployeeId === null ? "all" : selectedEmployeeId}
                    onChange={(e) => {
                      const val = e.target.value;
                      setSelectedEmployeeId(val === "all" ? null : val);
                    }}
                    style={{ fontSize: 13 }}
                    disabled={blockLoading}
                  >
                    <option value="all">Todo el local (Universal)</option>
                    {employees.map((emp) => (
                      <option key={emp.id} value={emp.id}>
                        {emp.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="mb-3 d-flex gap-2" role="group" aria-label="Tipo de bloqueo">
                  <button
                    type="button"
                    className={`btn btn-sm flex-fill ${blockMode === "day" ? "btn-dark" : "btn-outline-secondary"}`}
                    onClick={() => setBlockMode("day")}
                    disabled={blockLoading}
                  >
                    Día completo
                  </button>
                  <button
                    type="button"
                    className={`btn btn-sm flex-fill ${blockMode === "range" ? "btn-dark" : "btn-outline-secondary"}`}
                    onClick={() => setBlockMode("range")}
                    disabled={blockLoading}
                  >
                    Rango horario
                  </button>
                </div>

                {blockMode === "range" ? (
                  <>
                    <div className="row g-2 mb-2">
                      <div className="col-6">
                        <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                          Inicio
                        </label>
                        <input
                          type="time"
                          className="form-control form-control-sm"
                          value={rangeStart}
                          onChange={(e) => setRangeStart(e.target.value)}
                          disabled={blockLoading}
                        />
                      </div>
                      <div className="col-6">
                        <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                          Fin
                        </label>
                        <input
                          type="time"
                          className="form-control form-control-sm"
                          value={rangeEnd}
                          onChange={(e) => setRangeEnd(e.target.value)}
                          disabled={blockLoading}
                        />
                      </div>
                    </div>
                    <div className="mb-3">
                      <label className="form-label" style={{ fontSize: 12, fontWeight: 500 }}>
                        Motivo (opcional)
                      </label>
                      <input
                        className="form-control form-control-sm"
                        value={blockReason}
                        onChange={(e) => setBlockReason(e.target.value)}
                        placeholder="Ej: almuerzo, reunión..."
                        disabled={blockLoading}
                      />
                    </div>

                    <div className="d-flex justify-content-end gap-2">
                      <button
                        className="btn btn-outline-secondary btn-sm"
                        onClick={handleCloseBlockDay}
                        disabled={blockLoading}
                      >
                        Cerrar
                      </button>
                      <button
                        className="btn btn-dark btn-sm"
                        onClick={handleConfirmBlockTimeRange}
                        disabled={blockLoading}
                      >
                        {blockLoading ? "Procesando..." : "Bloquear rango"}
                      </button>
                    </div>
                  </>
                ) : blockLoading && !blockPreview ? (
              <p style={{ color: "var(--gray-600)", fontSize: 14 }}>Consultando información...</p>
            ) : (
              blockPreview && (
                <>
                  {/* ── Modo desbloquear ── */}
                  {blockPreview.alreadyBlocked ? (
                    <>
                      <p style={{ fontSize: 14, color: "var(--gray-700)" }}>
                        Este día está <b>bloqueado</b> para{" "}
                        {selectedEmployeeId && selectedEmployeeId !== "all" ? "este empleado" : "el local"}.
                      </p>
                      {blockPreview.affectedAppointments > 0 && (
                        <div className="alert alert-info py-2" style={{ fontSize: 13 }}>
                          ℹ️ Hay <b>{blockPreview.affectedAppointments} turno(s)</b> activos:{" "}
                          {blockPreview.clientNames.join(", ")}.
                        </div>
                      )}
                      <div className="d-flex justify-content-end gap-2 mt-3">
                        <button className="btn btn-outline-secondary btn-sm" onClick={handleCloseBlockDay}>
                          Cerrar
                        </button>
                        <button className="btn btn-success btn-sm" onClick={() => handleUnblockDay()}>
                          Desbloquear día
                        </button>
                      </div>
                    </>
                  ) : (
                    /* ── Modo bloquear ── */
                    <>
                      {blockPreview.affectedAppointments === 0 ? (
                        <p style={{ fontSize: 14, color: "var(--gray-600)" }}>
                          No hay turnos activos para{" "}
                          {selectedEmployeeId && selectedEmployeeId !== "all" ? "este empleado" : "esta jornada"}.
                        </p>
                      ) : (
                        <div className="mb-3">
                          <p style={{ fontSize: 14 }}>
                            Hay <b>{blockPreview.affectedAppointments} turno(s)</b> de{" "}
                            {selectedEmployeeId && selectedEmployeeId !== "all" ? "este empleado" : "varios clientes"}:{" "}
                            <span style={{ color: "var(--gray-600)" }}>{blockPreview.clientNames.join(", ")}</span>.
                          </p>
                          <div className="alert alert-warning py-2" style={{ fontSize: 13 }}>
                            {selectedEmployeeId && selectedEmployeeId !== "all"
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
                          value={blockReason}
                          onChange={(e) => setBlockReason(e.target.value)}
                          placeholder="Ej: feriado, enfermedad..."
                        />
                      </div>

                      <div className="d-flex flex-column gap-2">
                        {blockPreview.affectedAppointments > 0 && (
                          <button
                            className="btn btn-danger btn-sm fw-bold"
                            disabled={blockLoading || !blockReason.trim()}
                            onClick={() => handleConfirmBlockDay(true)}
                          >
                            {blockLoading ? "Procesando..." : "Cancelar turnos y Bloquear"}
                          </button>
                        )}

                        <button
                          className="btn btn-outline-danger btn-sm"
                          disabled={blockLoading}
                          onClick={() => handleConfirmBlockDay(false)}
                        >
                          {blockPreview.affectedAppointments > 0
                            ? "Bloquear sin cancelar (solo preventivo)"
                            : "Confirmar bloqueo"}
                        </button>

                        <button
                          className="btn btn-link btn-sm text-decoration-none text-secondary"
                          onClick={handleCloseBlockDay}
                          disabled={blockLoading}
                        >
                          Cerrar
                        </button>
                      </div>
                    </>
                  )}
                </>
              )
            )}
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
}