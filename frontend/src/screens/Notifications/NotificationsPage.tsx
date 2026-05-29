import { useEffect, useState } from "react";
import { notificationsApi } from "@/services/dataApi";
import type { AppNotification } from "@/services/types";
import Pagination from "@/components/Pagination/Pagination";

const PAGE_SIZE = 10;

export default function NotificationsPage() {
  const [items, setItems] = useState<AppNotification[]>([]);
  const [page, setPage] = useState(0);

  useEffect(() => {
    notificationsApi.list().then(setItems);
  }, []);

  const unread = items.filter((n) => !n.read).length;

  const markAll = async () => {
    await notificationsApi.markAllRead();
    notificationsApi.list().then(setItems);
  };

  const totalPages = Math.ceil(items.length / PAGE_SIZE);
  const paged = items.slice(page * PAGE_SIZE, page * PAGE_SIZE + PAGE_SIZE);

  const handlePageChange = (newPage: number) => {
    setPage(newPage);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  return (
    <div className="container-fluid p-0">
      <div className="d-flex flex-wrap justify-content-between align-items-end mb-4 gap-2">
        <div>
          <h1
            style={{ fontSize: 26, fontWeight: 600, letterSpacing: "-.4px" }}
            className="mb-1"
          >
            Notificaciones
          </h1>
          <p
            className="mb-0"
            style={{ color: "var(--gray-400)", fontSize: 14 }}
          >
            {unread > 0 ? `${unread} sin leer` : "Estás al día"} · {items.length} en total
          </p>
        </div>
        {unread > 0 && (
          <button className="btn-outline-teal" onClick={markAll}>
            Marcar todas como leídas
          </button>
        )}
      </div>

      <div className="card-soft p-0">
        {items.length === 0 && (
          <div className="p-4 text-center" style={{ color: "var(--gray-400)" }}>
            Sin notificaciones.
          </div>
        )}
        {paged.map((n) => (
          <div
            key={n.id}
            className="d-flex gap-3 p-3"
            style={{ borderBottom: "1px solid var(--gray-200)" }}
          >
            <div
              style={{
                width: 10,
                height: 10,
                borderRadius: "50%",
                marginTop: 7,
                flexShrink: 0,
                background: n.read ? "var(--gray-200)" : "var(--teal-400)",
              }}
            />
            <div className="flex-grow-1">
              <div className="d-flex justify-content-between gap-3">
                <div className="fw-semibold">{n.title}</div>
                <small style={{ color: "var(--gray-400)", whiteSpace: "nowrap" }}>
                  {new Date(n.date).toLocaleString("es-AR")}
                </small>
              </div>
              <div style={{ fontSize: 14, color: "var(--gray-600)" }}>
                {n.body}
              </div>
              <span className="chip chip-muted mt-1">{n.type}</span>
            </div>
          </div>
        ))}
      </div>

      <Pagination
        page={page}
        totalPages={totalPages}
        totalElements={items.length}
        pageSize={PAGE_SIZE}
        onPageChange={handlePageChange}
      />
    </div>
  );
}