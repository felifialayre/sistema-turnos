interface PaginationProps {
  page: number;           // 0-indexed
  totalPages: number;
  onPageChange: (page: number) => void;
  pageSize?: number;
  totalElements?: number;
  className?: string;
}

export default function Pagination({
  page,
  totalPages,
  onPageChange,
  pageSize,
  totalElements,
  className = "",
}: PaginationProps) {
  if (totalPages <= 1) return null;

  const pages: (number | "…")[] = [];
  if (totalPages <= 7) {
    for (let i = 0; i < totalPages; i++) pages.push(i);
  } else {
    pages.push(0);
    if (page > 2) pages.push("…");
    for (let i = Math.max(1, page - 1); i <= Math.min(totalPages - 2, page + 1); i++) {
      pages.push(i);
    }
    if (page < totalPages - 3) pages.push("…");
    pages.push(totalPages - 1);
  }

  const from = page * (pageSize ?? 10) + 1;
  const to = Math.min((page + 1) * (pageSize ?? 10), totalElements ?? 0);

  return (
    <div
      className={`d-flex align-items-center justify-content-between flex-wrap gap-2 mt-3 ${className}`}
      style={{ fontSize: 13 }}
    >
      {totalElements != null && pageSize != null ? (
        <span style={{ color: "var(--gray-400)" }}>
          {from}–{to} de {totalElements}
        </span>
      ) : (
        <span />
      )}

      <div className="d-flex align-items-center gap-1">
        <button
          className="btn btn-sm btn-outline-secondary"
          style={{ minWidth: 32 }}
          disabled={page === 0}
          onClick={() => onPageChange(page - 1)}
        >
          ‹
        </button>

        {pages.map((p, i) =>
          p === "…" ? (
            <span key={`ellipsis-${i}`} style={{ padding: "0 4px", color: "var(--gray-400)" }}>
              …
            </span>
          ) : (
            <button
              key={p}
              className={`btn btn-sm ${p === page ? "btn-teal" : "btn-outline-secondary"}`}
              style={{ minWidth: 32 }}
              onClick={() => onPageChange(p as number)}
            >
              {(p as number) + 1}
            </button>
          )
        )}

        <button
          className="btn btn-sm btn-outline-secondary"
          style={{ minWidth: 32 }}
          disabled={page === totalPages - 1}
          onClick={() => onPageChange(page + 1)}
        >
          ›
        </button>
      </div>
    </div>
  );
}