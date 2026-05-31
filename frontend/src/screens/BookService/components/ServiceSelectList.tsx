import { useState } from "react";

import Pagination from "@/components/Pagination/Pagination";
import { type PublicService } from "@/screens/PublicHome/publicMockData";

const PAGE_SIZE = 6;

interface ServiceSelectListProps {
  services: PublicService[];
  selectedId: string;
  onSelect: (id: string) => void;
}

export default function ServiceSelectList({ services, selectedId, onSelect }: ServiceSelectListProps) {
  const [query, setQuery] = useState("");
  const [page, setPage] = useState(0);

  const filtered = services.filter((s) => s.name.toLowerCase().includes(query.toLowerCase()));
  const totalPages = Math.ceil(filtered.length / PAGE_SIZE);
  const paged = filtered.slice(page * PAGE_SIZE, page * PAGE_SIZE + PAGE_SIZE);

  const handleSearch = (value: string) => {
    setQuery(value);
    setPage(0);
  };

  return (
    <>
      <div className="mb-3">
        <input
          type="text"
          className="form-control"
          placeholder="🔍 Buscar servicio..."
          value={query}
          onChange={(e) => handleSearch(e.target.value)}
        />
      </div>
      <div className="d-flex flex-column gap-2 mb-2">
        {paged.map((s) => {
          const selected = s.id === selectedId;
          return (
            <div
              key={s.id}
              onClick={() => onSelect(s.id)}
              className="d-flex align-items-center gap-3 p-3 rounded cursor-pointer"
              style={{
                border: `1.5px solid ${selected ? "var(--pt-teal)" : "var(--pt-gray-200)"}`,
                background: selected ? "var(--pt-teal-light)" : "white",
                cursor: "pointer",
              }}
            >
              <div className="flex-grow-1" style={{ minWidth: 0 }}>
                <div className="fw-semibold text-truncate">{s.name}</div>
                <div className="text-muted small mt-1 text-truncate">
                  {s.durationMin} min{s.staffLabel ? ` · ${s.staffLabel}` : ""}
                </div>
              </div>
              <div className="text-end flex-shrink-0">
                <div className="fw-bold" style={{ color: "var(--pt-teal-dark)", fontSize: 16 }}>
                  {s.price}
                </div>
                {s.depositLabel && <span className="pt-badge pt-badge-teal mt-1 d-inline-block">{s.depositLabel}</span>}
              </div>
            </div>
          );
        })}

        {filtered.length === 0 && (
          <div className="pt-card pt-text-center" style={{ color: "var(--pt-gray-500)", padding: "24px" }}>
            No hay servicios que coincidan con tu búsqueda.
          </div>
        )}
      </div>

      <Pagination
        page={page}
        totalPages={totalPages}
        totalElements={filtered.length}
        pageSize={PAGE_SIZE}
        onPageChange={setPage}
      />

      <div className="mb-2" />
    </>
  );
}
