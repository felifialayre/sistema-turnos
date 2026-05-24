import { useEffect, useMemo, useState } from "react";
import { clientsApi } from "@/services/dataApi";
import type { Client } from "@/services/types";

export default function ClientsPage() {
  const [items, setItems] = useState<Client[]>([]);
  const [query, setQuery] = useState("");
  useEffect(() => {
    clientsApi.list().then(setItems);
  }, []);
  const filtered = useMemo(
    () =>
      items.filter((client) =>
        `${client.name} ${client.email}`.toLowerCase().includes(query.toLowerCase()),
      ),
    [items, query],
  );

  return (
    <div className="container-fluid p-0">
      <div className="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
        <div>
          <h1
            style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }}
            className="mb-1"
          >
            Clientes
          </h1>
          <p
            className="mb-0"
            style={{ color: "var(--gray-400)", fontSize: 14 }}
          >
            {items.length} en total
          </p>
        </div>
        <input
          className="form-control"
          style={{ maxWidth: 280 }}
          placeholder="Buscar por nombre o email…"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
        />
      </div>

      <div className="card-soft p-0 overflow-hidden border">
        <div className="table-responsive">
          <table className="table align-middle mb-0">
            <thead>
              <tr
                style={{
                  fontSize: 12,
                  color: "var(--gray-400)",
                  textTransform: "uppercase",
                }}
              >
                <th className="ps-4">Cliente</th>
                <th>Email</th>
                <th>Teléfono</th>
                <th>Visitas</th>
                <th className="pe-4">Última</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((client) => (
                <tr key={client.id}>
                  <td className="ps-4 fw-medium">{client.name}</td>
                  <td>{client.email}</td>
                  <td>{client.phone}</td>
                  <td>
                    <span className="chip">{client.visits}</span>
                  </td>
                  <td className="pe-4">{client.lastVisit ?? "—"}</td>
                </tr>
              ))}
              {filtered.length === 0 && (
                <tr>
                  <td
                    colSpan={5}
                    className="text-center py-4"
                    style={{ color: "var(--gray-400)" }}
                  >
                    Sin resultados.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
