import type { Employee } from "@/services/types";

interface Props {
  items: Employee[];
  loading: boolean;
  onOpenServices: (employee: Employee) => void;
  onOpenAvailability: (employee: Employee) => void;
  onEdit: (employee: Employee) => void;
  onDelete: (employee: Employee) => void;
  onToggle: (employee: Employee) => void;
}

export function EmployeesTable({
  items,
  loading,
  onOpenServices,
  onOpenAvailability,
  onEdit,
  onDelete,
  onToggle,
}: Props) {
  return (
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
            {items.map((employee) => (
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
                <td className={`${!employee.active && "opacity-50"}`}>
                  <div style={{ fontSize: 13 }}>{employee.email ?? "—"}</div>
                  {employee.phone && <div style={{ fontSize: 12, color: "var(--gray-500)" }}>{employee.phone}</div>}
                </td>
                <td>
                  <span className={`chip ${!employee.active && "chip-muted"}`}>
                    {employee.providerProfile
                      ? employee.active
                        ? "atiende"
                        : "no atiende"
                      : employee.active
                        ? "activo"
                        : "inactivo"}
                  </span>
                </td>
                <td className="text-end pe-4">
                  <div className="d-flex justify-content-end gap-3">
                    <button
                      className="btn btn-link p-0 text-decoration-none fw-medium text-secondary"
                      style={{ fontSize: 14 }}
                      onClick={() => onOpenServices(employee)}
                      disabled={loading}
                    >
                      Servicios
                    </button>
                    <button
                      className="btn btn-link p-0 text-decoration-none fw-medium text-secondary"
                      style={{ fontSize: 14 }}
                      onClick={() => onOpenAvailability(employee)}
                      disabled={loading}
                    >
                      Disponibilidad
                    </button>
                    <button
                      className="btn btn-link p-0 text-decoration-none fw-medium"
                      style={{ color: "var(--teal-600)", fontSize: 14 }}
                      onClick={() => onEdit(employee)}
                      disabled={loading}
                    >
                      Editar
                    </button>
                    {!employee.providerProfile && (
                      <button
                        className="btn btn-link p-0 text-danger text-decoration-none fw-medium"
                        style={{ fontSize: 14 }}
                        onClick={() => onDelete(employee)}
                        disabled={loading}
                      >
                        Eliminar
                      </button>
                    )}
                    <button
                      className="btn btn-link p-0 text-muted text-decoration-none fw-medium"
                      style={{ fontSize: 14 }}
                      onClick={() => onToggle(employee)}
                      disabled={loading}
                    >
                      {employee.providerProfile
                        ? employee.active
                          ? "Dejar de atender"
                          : "Volver a atender"
                        : employee.active
                          ? "Desactivar"
                          : "Activar"}
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
