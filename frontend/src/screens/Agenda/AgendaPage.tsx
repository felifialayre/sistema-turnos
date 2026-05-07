import { useEffect, useMemo, useState } from "react";

import { appointmentsApi } from "@/services/dataApi";
import type { Appointment } from "@/services/types";

export default function AgendaPage() {
  const [appts, setAppts] = useState<Appointment[]>([]);
  const [date, setDate] = useState<string>(() => new Date().toISOString().slice(0, 10));
  useEffect(() => {
    appointmentsApi.list().then(setAppts);
  }, []);

  const filtered = useMemo(
    () => appts.filter((a) => a.date === date).sort((a, b) => a.time.localeCompare(b.time)),
    [appts, date],
  );

  return (
    <div className="container-fluid p-0">
      <div className="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
        <div>
          <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">
            Agenda
          </h1>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            {filtered.length} turnos para esta fecha
          </p>
        </div>
        <input
          type="date"
          className="form-control"
          style={{ maxWidth: 200 }}
          value={date}
          onChange={(e) => setDate(e.target.value)}
        />
      </div>

      {filtered.length === 0 ? (
        <div className="card-soft p-4 text-center" style={{ color: "var(--gray-400)" }}>
          No hay turnos en esta fecha.
        </div>
      ) : (
        <div className="row g-3">
          {filtered.map((a) => (
            <div className="col-12 col-md-6 col-xl-4" key={a.id}>
              <div className="card-soft p-3 d-flex justify-content-between align-items-start">
                <div>
                  <div
                    style={{
                      fontFamily: "var(--mono)",
                      color: "var(--teal-600)",
                      fontWeight: 600,
                    }}
                  >
                    {a.time}
                  </div>
                  <div className="fw-medium">{a.clientName}</div>
                  <div style={{ fontSize: 13, color: "var(--gray-600)" }}>{a.serviceName}</div>
                </div>
                <span
                  className={`chip ${a.status === "pendiente" ? "chip-warn" : a.status === "cancelado" ? "chip-error" : ""}`}
                >
                  {a.status}
                </span>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
