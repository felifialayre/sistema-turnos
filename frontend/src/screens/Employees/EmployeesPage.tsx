import { type FormEvent, useEffect, useState, useRef } from "react";
import { Alert, Modal } from "react-bootstrap";

import { LS_EMPLOYEES_SYNC, employeesApi } from "@/services/employeesApi";
import { servicesApi } from "@/services/servicesApi";
import type { Employee, EmployeeAvailabilityConfig, EmployeeAvailabilityImpact, Service } from "@/services/types";

interface FormState {
  name: string;
  role: string;
  contact: string;
}

const empty: FormState = { name: "", role: "", contact: "" };
const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const phonePattern = /^\+?[0-9][0-9\s().-]{6,19}$/;
const dayLabels = ["Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"];

function isValidContact(contact: string) {
  return emailPattern.test(contact) || phonePattern.test(contact);
}

function formatDate(date: string) {
  return new Date(`${date}T12:00:00`).toLocaleDateString("es-AR", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  });
}

export default function EmployeesPage() {
  const [items, setItems] = useState<Employee[]>([]);
  const [showModal, setShow] = useState(false);
  const [servicesModalEmployee, setServicesModalEmployee] = useState<Employee | null>(null);
  const [availabilityModalEmployee, setAvailabilityModalEmployee] = useState<Employee | null>(null);
  const [availabilityConfigs, setAvailabilityConfigs] = useState<EmployeeAvailabilityConfig[]>([]);
  const [availabilityLoading, setAvailabilityLoading] = useState(false);
  const [availabilitySaving, setAvailabilitySaving] = useState(false);
  const [availabilityCheckingImpact, setAvailabilityCheckingImpact] = useState(false);
  const [availabilityImpact, setAvailabilityImpact] = useState<EmployeeAvailabilityImpact | null>(null);
  const [availabilityError, setAvailabilityError] = useState<string | null>(null);
  const [catalogServices, setCatalogServices] = useState<Service[]>([]);
  const [assignedServiceIds, setAssignedServiceIds] = useState<Set<string>>(new Set());
  const [originalAssignedServiceIds, setOriginalAssignedServiceIds] = useState<Set<string>>(new Set());
  const [servicesLoading, setServicesLoading] = useState(false);
  const [servicesSaving, setServicesSaving] = useState(false);
  const [servicesCheckingImpact, setServicesCheckingImpact] = useState(false);
  const [servicesError, setServicesError] = useState<string | null>(null);
  const [editing, setEditing] = useState<Employee | null>(null);
  const [form, setForm] = useState<FormState>(empty);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const isSubmittingRef = useRef(false);

  const reload = () => employeesApi.list().then(setItems);

  useEffect(() => {
    reload().catch((err) => setError(err instanceof Error ? err.message : "Error al cargar empleados"));

    const handleSync = (e: StorageEvent) => {
      if (e.key === LS_EMPLOYEES_SYNC) {
        reload().catch((err) => setError(err instanceof Error ? err.message : "Error al cargar empleados"));
      }
    };

    window.addEventListener("storage", handleSync);
    return () => window.removeEventListener("storage", handleSync);
  }, []);

  useEffect(() => {
    if (!servicesModalEmployee) return;

    setServicesLoading(true);
    setServicesError(null);

    Promise.all([servicesApi.list(), employeesApi.assignedServices(servicesModalEmployee.id)])
      .then(([services, assignedServices]) => {
        setCatalogServices(services.filter((service) => service.active).sort((a, b) => a.name.localeCompare(b.name)));
        const assignedIds = new Set(assignedServices.map((service) => service.id));
        setAssignedServiceIds(assignedIds);
        setOriginalAssignedServiceIds(assignedIds);
      })
      .catch((err) => setServicesError(err instanceof Error ? err.message : "Error al cargar servicios"))
      .finally(() => setServicesLoading(false));
  }, [servicesModalEmployee]);

  useEffect(() => {
    if (!availabilityModalEmployee) return;

    setAvailabilityLoading(true);
    setAvailabilityError(null);
    setAvailabilityImpact(null);

    employeesApi
      .availability(availabilityModalEmployee.id)
      .then((configs) => setAvailabilityConfigs([...configs].sort((a, b) => a.dayOfWeek - b.dayOfWeek)))
      .catch((err) => setAvailabilityError(err instanceof Error ? err.message : "Error al cargar disponibilidad"))
      .finally(() => setAvailabilityLoading(false));
  }, [availabilityModalEmployee]);

  const openCreate = () => {
    setEditing(null);
    setForm(empty);
    setError(null);
    setLoading(false);
    isSubmittingRef.current = false;
    setShow(true);
  };

  const openEdit = (employee: Employee) => {
    setEditing(employee);
    setForm({ name: employee.name, role: employee.role, contact: employee.contact });
    setError(null);
    setLoading(false);
    isSubmittingRef.current = false;
    setShow(true);
  };

  const submit = async (e: FormEvent) => {
    e.preventDefault();

    if (isSubmittingRef.current) return;
    isSubmittingRef.current = true;

    setError(null);

    const name = form.name.trim();
    const role = form.role.trim();
    const contact = form.contact.trim();

    if (!name) {
      isSubmittingRef.current = false;
      return setError("El nombre no puede estar vacío.");
    }
    if (!role) {
      isSubmittingRef.current = false;
      return setError("El rol no puede estar vacío.");
    }
    if (!contact) {
      isSubmittingRef.current = false;
      return setError("El contacto no puede estar vacío.");
    }
    if (!isValidContact(contact)) {
      isSubmittingRef.current = false;
      return setError("El contacto debe ser un email o teléfono válido.");
    }

    setLoading(true);
    try {
      if (editing) await employeesApi.update(editing.id, { name, role, contact });
      else await employeesApi.create({ name, role, contact });
      await reload();
      setShow(false);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Error al guardar el empleado");
      setLoading(false);
      isSubmittingRef.current = false;
    }
  };

  const toggle = async (employee: Employee) => {
    setError(null);
    setLoading(true);
    try {
      if (employee.active) await employeesApi.deactivate(employee.id);
      else await employeesApi.activate(employee.id);
      await reload();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Error al actualizar el empleado");
    } finally {
      setLoading(false);
    }
  };

  const handleDelete = async (employee: Employee) => {
    if (employee.providerProfile) return;
    if (!window.confirm(`¿Estás seguro que querés borrar a "${employee.name}"?`)) return;
    setError(null);
    setLoading(true);
    try {
      await employeesApi.del(employee.id);
      await reload();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Error al borrar el empleado");
    } finally {
      setLoading(false);
    }
  };

  const toggleServiceSelection = async (serviceId: string) => {
    if (!servicesModalEmployee || servicesSaving || servicesCheckingImpact) return;

    const isRemoving = assignedServiceIds.has(serviceId);
    if (isRemoving && originalAssignedServiceIds.has(serviceId)) {
      setServicesCheckingImpact(true);
      setServicesError(null);
      try {
        const impact = await employeesApi.removalImpact(servicesModalEmployee.id, serviceId);
        if (
          impact.affectedFutureAppointments > 0 &&
          !window.confirm(
            `Quitar este servicio afectaría ${impact.affectedFutureAppointments} turno(s) futuro(s). Los turnos no se eliminan. ¿Querés continuar?`,
          )
        ) {
          return;
        }
      } catch (err) {
        setServicesError(err instanceof Error ? err.message : "Error al consultar turnos afectados");
        return;
      } finally {
        setServicesCheckingImpact(false);
      }
    }

    setAssignedServiceIds((current) => {
      const next = new Set(current);
      if (next.has(serviceId)) next.delete(serviceId);
      else next.add(serviceId);
      return next;
    });
  };

  const saveAssignedServices = async () => {
    if (!servicesModalEmployee) return;

    setServicesSaving(true);
    setServicesError(null);
    try {
      await employeesApi.replaceAssignedServices(servicesModalEmployee.id, [...assignedServiceIds]);
      setServicesModalEmployee(null);
    } catch (err) {
      setServicesError(err instanceof Error ? err.message : "Error al guardar servicios");
    } finally {
      setServicesSaving(false);
    }
  };

  const updateAvailabilityConfig = (dayOfWeek: number, patch: Partial<EmployeeAvailabilityConfig>) => {
    setAvailabilityImpact(null);
    setAvailabilityConfigs((current) =>
      current.map((config) => (config.dayOfWeek === dayOfWeek ? { ...config, ...patch } : config)),
    );
  };

  const closeAvailabilityModal = () => {
    setAvailabilityModalEmployee(null);
    setAvailabilityImpact(null);
    setAvailabilityError(null);
  };

  const saveAvailability = async () => {
    if (!availabilityModalEmployee) return;

    setAvailabilityError(null);

    const invalidConfig = availabilityConfigs.find(
      (config) =>
        config.pauseMinutes < 0 ||
        (config.active && (!config.startTime || !config.endTime || config.endTime <= config.startTime)),
    );
    if (invalidConfig) {
      setAvailabilityError("Revisá que los horarios activos tengan fin posterior al inicio y pausa válida.");
      return;
    }

    for (const config of availabilityConfigs) {
      if (!config.active) continue;

      if (!config.startTime || !config.endTime) {
        setAvailabilityError(`Completá los horarios de inicio y fin para el ${dayLabels[config.dayOfWeek - 1]}.`);
        return;
      }

      const [startH, startM] = config.startTime.split(":").map(Number);
      const [endH, endM] = config.endTime.split(":").map(Number);

      let durationMins = (endH * 60 + endM) - (startH * 60 + startM);

      if (durationMins < 0) {
        durationMins += 24 * 60;
      }

      if (durationMins === 0) {
        setAvailabilityError(`El inicio y fin no pueden ser iguales en el ${dayLabels[config.dayOfWeek - 1]}.`);
        return;
      }

      if (config.pauseMinutes < 0) {
        setAvailabilityError(`La pausa no puede ser negativa en el ${dayLabels[config.dayOfWeek - 1]}.`);
        return;
      }

      if (config.pauseMinutes >= durationMins) {
        setAvailabilityError(
          `La pausa (${config.pauseMinutes} min) no puede ser mayor o igual a la duración del turno (${durationMins} min) en el ${dayLabels[config.dayOfWeek - 1]}.`
        );
        return;
      }
    }

    if (!availabilityImpact) {
      setAvailabilityCheckingImpact(true);
      try {
        const impact = await employeesApi.availabilityImpact(availabilityModalEmployee.id, availabilityConfigs);
        if (impact.affectedFutureAppointments > 0) {
          setAvailabilityImpact(impact);
          return;
        }
      } catch (err) {
        setAvailabilityError(err instanceof Error ? err.message : "Error al consultar turnos afectados");
        return;
      } finally {
        setAvailabilityCheckingImpact(false);
      }
    }

    setAvailabilitySaving(true);
    try {
      await employeesApi.updateAvailability(availabilityModalEmployee.id, availabilityConfigs);
      closeAvailabilityModal();
    } catch (err) {
      setAvailabilityError(err instanceof Error ? err.message : "Error al guardar disponibilidad");
    } finally {
      setAvailabilitySaving(false);
    }
  };

  const sortedItems = [...items].sort((a, b) => {
    if (a.active !== b.active) return a.active ? -1 : 1;
    return a.name.localeCompare(b.name);
  });

  return (
  <div className="container-fluid p-0">
    <div className="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
      <div>
        <h1 className="mb-1" style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }}>
          Personas que atienden
        </h1>
        <p className="mb-0 text-secondary" style={{ fontSize: 14 }}>
          {items.length} {items.length === 1 ? "persona" : "personas"} · {items.filter((e) => e.active).length}{" "}
          activos
        </p>
      </div>
      <button className="btn-teal" onClick={openCreate}>
        + Nueva persona
      </button>
    </div>

    {error && !showModal && (
      <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
        {error}
      </Alert>
    )}

    {items.length === 0 ? (
      <div className="card-soft p-4 text-center">
        <p className="mb-3 text-muted">Todavía no cargaste personas que atiendan.</p>
        <button className="btn-teal" onClick={openCreate}>
          Cargar la primera
        </button>
      </div>
    ) : (
      <div className="card-soft p-0 overflow-hidden border">
        <div className="table-responsive">
          <table className="table align-middle mb-0">
            <thead className="bg-light">
              <tr className="text-uppercase text-muted" style={{ fontSize: 12 }}>
                <th className="ps-4 py-3">Empleado</th>
                <th className="py-3">Rol</th>
                <th className="py-3">Contacto</th>
                <th className="py-3">Estado</th>
                <th className="text-end pe-4 py-3">Acciones</th>
              </tr>
            </thead>
            <tbody>
              {sortedItems.map((employee) => (
                <tr key={employee.id}>
                  <td className={`ps-4 fw-medium ${!employee.active && "opacity-50"}`}>
                    {employee.name}
                    {employee.providerProfile && (
                      <span className="chip ms-2" style={{ fontSize: 11 }}>
                        yo
                      </span>
                    )}
                  </td>
                  <td className={`${!employee.active && "opacity-50"}`}>{employee.role}</td>
                  <td className={`${!employee.active && "opacity-50"}`}>{employee.contact}</td>
                  <td>
                    <span className={`chip ${!employee.active && "chip-muted"}`}>
                      {employee.providerProfile
                        ? employee.active ? "atiende" : "no atiende"
                        : employee.active ? "activo" : "inactivo"}
                    </span>
                  </td>
                  <td className="text-end pe-4">
                    <div className="d-flex justify-content-end gap-3">
                      <button
                        className="btn btn-link p-0 text-decoration-none fw-medium text-secondary"
                        style={{ fontSize: 14 }}
                        onClick={() => setServicesModalEmployee(employee)}
                        disabled={loading}
                      >
                        Servicios
                      </button>
                      <button
                        className="btn btn-link p-0 text-decoration-none fw-medium text-secondary"
                        style={{ fontSize: 14 }}
                        onClick={() => setAvailabilityModalEmployee(employee)}
                        disabled={loading}
                      >
                        Disponibilidad
                      </button>
                      <button
                        className="btn btn-link p-0 text-decoration-none fw-medium"
                        style={{ color: "var(--teal-600)", fontSize: 14 }}
                        onClick={() => openEdit(employee)}
                        disabled={loading}
                      >
                        Editar
                      </button>
                      {!employee.providerProfile && (
                        <button
                          className="btn btn-link p-0 text-danger text-decoration-none fw-medium"
                          style={{ fontSize: 14 }}
                          onClick={() => handleDelete(employee)}
                          disabled={loading}
                        >
                          Eliminar
                        </button>
                      )}
                      <button
                        className="btn btn-link p-0 text-muted text-decoration-none fw-medium"
                        style={{ fontSize: 14 }}
                        onClick={() => toggle(employee)}
                        disabled={loading}
                      >
                        {employee.providerProfile
                          ? employee.active ? "Dejar de atender" : "Volver a atender"
                          : employee.active ? "Desactivar" : "Activar"}
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    )}

      <Modal show={showModal} onHide={() => setShow(false)} centered>
        <Modal.Header closeButton>
          <Modal.Title style={{ fontSize: 18 }}>{editing ? "Editar persona" : "Nueva persona"}</Modal.Title>
        </Modal.Header>
        <form onSubmit={submit}>
          <Modal.Body>
            {error && (
              <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
                {error}
              </Alert>
            )}
            <div className="mb-3">
              <label className="form-label" style={{ fontSize: 12 }}>
                Nombre
              </label>
              <input
                className="form-control"
                value={form.name}
                maxLength={100}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
              />
            </div>
            <div className="mb-3">
              <label className="form-label" style={{ fontSize: 12 }}>
                Rol
              </label>
              <input
                className="form-control"
                value={form.role}
                maxLength={100}
                onChange={(e) => setForm({ ...form, role: e.target.value })}
              />
            </div>
            <div>
              <label className="form-label" style={{ fontSize: 12 }}>
                Contacto
              </label>
              <input
                className="form-control"
                value={form.contact}
                maxLength={120}
                placeholder="mail@ejemplo.com o +54 11 1234-5678"
                onChange={(e) => setForm({ ...form, contact: e.target.value })}
              />
            </div>
          </Modal.Body>
          <Modal.Footer>
            <button
              type="button"
              className="btn btn-link"
              style={{ color: "var(--gray-600)" }}
              onClick={() => setShow(false)}
            >
              Cancelar
            </button>
            <button type="submit" className="btn-teal" disabled={loading}>
              {loading ? "Guardando..." : "Guardar"}
            </button>
          </Modal.Footer>
        </form>
      </Modal>

      <Modal show={Boolean(servicesModalEmployee)} onHide={() => setServicesModalEmployee(null)} centered>
        <Modal.Header closeButton>
          <Modal.Title style={{ fontSize: 18 }}>Servicios de {servicesModalEmployee?.name}</Modal.Title>
        </Modal.Header>
        <Modal.Body>
          {servicesError && (
            <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
              {servicesError}
            </Alert>
          )}

          {servicesLoading ? (
            <p className="mb-0" style={{ color: "var(--gray-600)", fontSize: 14 }}>
              Cargando servicios...
            </p>
          ) : catalogServices.length === 0 ? (
            <p className="mb-0" style={{ color: "var(--gray-600)", fontSize: 14 }}>
              No hay servicios activos para asignar.
            </p>
          ) : (
            <div className="d-grid gap-2">
              {catalogServices.map((service) => (
                <label
                  key={service.id}
                  className="d-flex align-items-center justify-content-between border rounded px-3 py-2"
                  style={{ cursor: "pointer" }}
                >
                  <span>
                    <span className="d-block fw-medium">{service.name}</span>
                    <span style={{ color: "var(--gray-500)", fontSize: 12 }}>
                      {service.durationMinutes} min · ${service.price}
                    </span>
                  </span>
                  <input
                    type="checkbox"
                    checked={assignedServiceIds.has(service.id)}
                    onChange={() => toggleServiceSelection(service.id)}
                    disabled={servicesSaving || servicesCheckingImpact}
                  />
                </label>
              ))}
            </div>
          )}
        </Modal.Body>
        <Modal.Footer>
          <button
            type="button"
            className="btn btn-link"
            style={{ color: "var(--gray-600)" }}
            onClick={() => setServicesModalEmployee(null)}
            disabled={servicesSaving || servicesCheckingImpact}
          >
            Cerrar
          </button>
          <button
            type="button"
            className="btn-teal"
            onClick={saveAssignedServices}
            disabled={servicesLoading || servicesSaving || servicesCheckingImpact}
          >
            {servicesSaving ? "Guardando..." : servicesCheckingImpact ? "Consultando..." : "Guardar"}
          </button>
        </Modal.Footer>
      </Modal>

      <Modal
        show={Boolean(availabilityModalEmployee)}
        onHide={closeAvailabilityModal}
        centered
        size="lg"
      >
        <Modal.Header closeButton>
          <Modal.Title style={{ fontSize: 18 }}>Disponibilidad de {availabilityModalEmployee?.name}</Modal.Title>
        </Modal.Header>
        <Modal.Body>
          {availabilityError && (
            <Alert variant="danger" className="py-2" style={{ fontSize: 13 }}>
              {availabilityError}
            </Alert>
          )}

          {availabilityImpact && availabilityImpact.affectedFutureAppointments > 0 && (
            <Alert variant="warning" className="py-2" style={{ fontSize: 13 }}>
              <div className="fw-medium mb-2">
                Este cambio dejaría {availabilityImpact.affectedFutureAppointments} turno(s) futuro(s) fuera de
                disponibilidad. Los turnos no se cancelan.
              </div>
              <div className="d-grid gap-2">
                {availabilityImpact.appointmentsOutsideAvailability.map((appointment) => (
                  <div
                    key={appointment.id}
                    className="rounded border bg-white px-2 py-2 d-flex flex-column flex-md-row justify-content-between gap-1"
                  >
                    <span>
                      <strong>{appointment.clientName}</strong> · {appointment.serviceName}
                    </span>
                    <span style={{ color: "var(--gray-600)" }}>
                      {formatDate(appointment.date)} · {appointment.startTime.slice(0, 5)}-
                      {appointment.endTime.slice(0, 5)}
                    </span>
                  </div>
                ))}
              </div>
            </Alert>
          )}

          {availabilityLoading ? (
            <p className="mb-0" style={{ color: "var(--gray-600)", fontSize: 14 }}>
              Cargando disponibilidad...
            </p>
          ) : (
            <div className="d-grid gap-2">
              {availabilityConfigs.map((config) => (
                <div key={config.dayOfWeek} className="border rounded px-3 py-2">
                  <div className="row g-2 align-items-center">
                    <div className="col-12 col-md-3">
                      <label className="d-flex align-items-center gap-2 mb-0 fw-medium">
                        <input
                          type="checkbox"
                          checked={config.active}
                          disabled={availabilitySaving || availabilityCheckingImpact}
                          onChange={(e) => updateAvailabilityConfig(config.dayOfWeek, { active: e.target.checked })}
                        />
                        {dayLabels[config.dayOfWeek - 1]}
                      </label>
                    </div>
                    <div className="col-6 col-md-3">
                      <label className="form-label mb-1" style={{ fontSize: 11 }}>
                        Inicio
                      </label>
                      <input
                        type="time"
                        className="form-control"
                        value={config.startTime.slice(0, 5)}
                        disabled={!config.active || availabilitySaving || availabilityCheckingImpact}
                        onChange={(e) =>
                          updateAvailabilityConfig(config.dayOfWeek, { startTime: `${e.target.value}:00` })
                        }
                      />
                    </div>
                    <div className="col-6 col-md-3">
                      <label className="form-label mb-1" style={{ fontSize: 11 }}>
                        Fin
                      </label>
                      <input
                        type="time"
                        className="form-control"
                        value={config.endTime.slice(0, 5)}
                        disabled={!config.active || availabilitySaving || availabilityCheckingImpact}
                        onChange={(e) =>
                          updateAvailabilityConfig(config.dayOfWeek, { endTime: `${e.target.value}:00` })
                        }
                      />
                    </div>
                    <div className="col-12 col-md-3">
                      <label className="form-label mb-1" style={{ fontSize: 11 }}>
                        Pausa
                      </label>
                      <input
                        type="number"
                        min={0}
                        className="form-control"
                        value={config.pauseMinutes}
                        disabled={availabilitySaving || availabilityCheckingImpact}
                        onChange={(e) =>
                          updateAvailabilityConfig(config.dayOfWeek, {
                            pauseMinutes: Number(e.target.value),
                          })
                        }
                      />
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </Modal.Body>
        <Modal.Footer>
          <button
            type="button"
            className="btn btn-link"
            style={{ color: "var(--gray-600)" }}
            onClick={closeAvailabilityModal}
            disabled={availabilitySaving || availabilityCheckingImpact}
          >
            Cerrar
          </button>
          <button
            type="button"
            className="btn-teal"
            onClick={saveAvailability}
            disabled={availabilityLoading || availabilitySaving || availabilityCheckingImpact}
          >
            {availabilitySaving
              ? "Guardando..."
              : availabilityCheckingImpact
                ? "Consultando..."
                : availabilityImpact
                  ? "Guardar de todos modos"
                  : "Guardar"}
          </button>
        </Modal.Footer>
      </Modal>
    </div>
  );
}
