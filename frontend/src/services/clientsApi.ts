import { api } from "@/services/apiClient";
import { type PageResponse } from "@/services/pagination";
import { type CancellationActor } from "@/models/enums";

import type { Client } from "./types";

const buildQuery = (page: number, pageSize: number, sort?: string) =>
  `?page=${encodeURIComponent(page)}&size=${encodeURIComponent(pageSize)}${sort ? `&sort=${encodeURIComponent(sort)}` : ""}`;

export interface ClientCancellation {
  appointmentId: number;
  date: string;
  startTime: string;
  endTime: string;
  serviceName: string | null;
  cancelledBy: CancellationActor;
  cancellationReason: string | null;
  cancelledAt: string | null;
}

export interface ClientCancellationHistory {
  clientId: string;
  clientName: string;
  total: number;
  byClient: number;
  byProvider: number;
  cancellations: ClientCancellation[];
}

export const clientsApi = {
  list: (page: number = 0, pageSize: number = 10, sort?: string) =>
    api.get<PageResponse<Client>>(`/clients${buildQuery(page, pageSize, sort)}`),
  cancellations: (clientId: string) =>
    api.get<ClientCancellationHistory>(`/clients/${encodeURIComponent(clientId)}/cancellations`),
};
