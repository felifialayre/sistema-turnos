import { useState, useEffect } from "react";
import { useAuth } from "@/models/auth/AuthContext";
import { servicesApi } from "@/services/servicesApi";
import type { Service } from "@/services/types";

export default function DashboardPage() {
  const { user } = useAuth();
  const [services, setServices] = useState<Service[]>([]);

  useEffect(() => {
    servicesApi.list().then(setServices).catch(() => setServices([]));
  }, []);

  const stats = [
    { label: "Servicios activos", value: services.filter((s) => s.active).length, hint: `${services.length} en total` },
    { label: "Turnos hoy",        value: "-", hint: "Próximamente" },
    { label: "Clientes",          value: "-", hint: "Próximamente" },
    { label: "Notificaciones",    value: "-", hint: "Próximamente" },
  ];

  return (
    <div className="container-fluid p-0">
      <div className="d-flex flex-wrap align-items-end justify-content-between mb-4 gap-2">
        <div>
          <h1 style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }} className="mb-1">Dashboard</h1>
          <p className="mb-0" style={{ color: "var(--gray-400)", fontSize: 14 }}>
            Rubro: <span className="chip">{user?.rubro}</span>
          </p>
        </div>
      </div>

      <div className="row g-3">
        {stats.map((s) => (
          <div key={s.label} className="col-12 col-sm-6 col-xl-3">
            <div className="card-soft p-3">
              <div style={{ fontSize: 12, color: "var(--gray-400)", textTransform: "uppercase", letterSpacing: ".05em" }}>{s.label}</div>
              <div style={{ fontSize: 32, fontWeight: 600, color: "var(--navy-900)" }}>{s.value}</div>
              <div style={{ fontSize: 12, color: "var(--gray-600)" }}>{s.hint}</div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}