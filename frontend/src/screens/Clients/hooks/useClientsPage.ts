import { useEffect, useMemo, useState } from "react";

import { clientsApi, type ClientCancellationHistory } from "@/services/clientsApi";
import { type PageResponse } from "@/services/pagination";
import type { Client } from "@/services/types";

export const PAGE_SIZE = 10;
export const HISTORY_PAGE_SIZE = 5;

export function useClientsPage() {
  const [items, setItems] = useState<Client[]>([]);
  const [totalItems, setTotalItems] = useState(0);
  const [query, setQuery] = useState("");
  const [page, setPage] = useState(0);

  const [history, setHistory] = useState<ClientCancellationHistory | null>(null);
  const [loadingHistory, setLoadingHistory] = useState(false);
  const [historyPage, setHistoryPage] = useState(0);

  const reload = (pageNum: number) => {
    clientsApi.list(pageNum, PAGE_SIZE).then((response: PageResponse<Client>) => {
      setItems(response.content);
      setTotalItems(response.totalElements);
    });
  };

  useEffect(() => {
    reload(page);
  }, [page]);

  const filtered = useMemo(
    () => items.filter((c) => `${c.name} ${c.email}`.toLowerCase().includes(query.toLowerCase())),
    [items, query],
  );

  const totalPages = Math.ceil(totalItems / PAGE_SIZE);

  const handleSearch = (value: string) => {
    setQuery(value);
    setPage(0);
  };

  const handlePageChange = (p: number) => {
    setPage(p);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const openHistory = async (client: Client) => {
    setLoadingHistory(true);
    setHistoryPage(0);
    setHistory({ clientId: client.id, clientName: client.name, total: 0, byClient: 0, byProvider: 0, cancellations: [] });
    try {
      const h = await clientsApi.cancellations(client.id);
      setHistory(h);
    } catch {
      setHistory({ clientId: client.id, clientName: client.name, total: 0, byClient: 0, byProvider: 0, cancellations: [] });
    } finally {
      setLoadingHistory(false);
    }
  };

  const historyTotalPages = history ? Math.ceil(history.cancellations.length / HISTORY_PAGE_SIZE) : 0;
  const pagedCancellations = history
    ? history.cancellations.slice(historyPage * HISTORY_PAGE_SIZE, historyPage * HISTORY_PAGE_SIZE + HISTORY_PAGE_SIZE)
    : [];

  return {
    filtered,
    totalItems,
    page,
    query,
    totalPages,
    history,
    setHistory,
    loadingHistory,
    historyPage,
    setHistoryPage,
    historyTotalPages,
    pagedCancellations,
    handleSearch,
    handlePageChange,
    openHistory,
  };
}

export type UseClientsPageReturn = ReturnType<typeof useClientsPage>;
