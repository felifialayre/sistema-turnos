import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { BASE_API_URL } from "@/config/app-query-client";
import {
  CatalogService,
  CatalogServiceCreateRequest,
  CatalogServicePatchRequest,
  CatalogServiceSchema,
} from "@/models/CatalogService";

import { useAccessTokenGetter, useHandleResponse } from "./TokenContext";

export function useCatalogServiceList(active?: boolean) {
  const getAccessToken = useAccessTokenGetter();
  const handleResponse = useHandleResponse();
  const queryParams = active === undefined ? "" : `?active=${active}`;

  return useQuery({
    queryKey: ["catalog-services", active],
    queryFn: async (): Promise<CatalogService[]> => {
      const response = await fetch(`${BASE_API_URL}/catalog-services${queryParams}`, {
        method: "GET",
        headers: {
          Accept: "application/json",
          Authorization: `Bearer ${await getAccessToken()}`,
        },
      });

      return handleResponse(response, (json) => CatalogServiceSchema.array().parse(json));
    },
  });
}

export function useCatalogService(id: string) {
  const getAccessToken = useAccessTokenGetter();
  const handleResponse = useHandleResponse();

  return useQuery({
    queryKey: ["catalog-service", id],
    queryFn: async (): Promise<CatalogService> => {
      const response = await fetch(`${BASE_API_URL}/catalog-services/${id}`, {
        method: "GET",
        headers: {
          Accept: "application/json",
          Authorization: `Bearer ${await getAccessToken()}`,
        },
      });

      return handleResponse(response, (json) => CatalogServiceSchema.parse(json));
    },
  });
}

export function useCatalogServiceCreate() {
  const getAccessToken = useAccessTokenGetter();
  const handleResponse = useHandleResponse();
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: async (data: CatalogServiceCreateRequest): Promise<CatalogService> => {
      const response = await fetch(`${BASE_API_URL}/catalog-services`, {
        method: "POST",
        headers: {
          Accept: "application/json",
          Authorization: `Bearer ${await getAccessToken()}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify(data),
      });

      return handleResponse(response, (json) => CatalogServiceSchema.parse(json));
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["catalog-services"] }),
  });
}

export function useCatalogServiceUpdate() {
  const getAccessToken = useAccessTokenGetter();
  const handleResponse = useHandleResponse();
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: async ({ id, data }: { id: number; data: CatalogServicePatchRequest }): Promise<CatalogService> => {
      const response = await fetch(`${BASE_API_URL}/catalog-services/${id}`, {
        method: "PATCH",
        headers: {
          Accept: "application/json",
          Authorization: `Bearer ${await getAccessToken()}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify(data),
      });

      return handleResponse(response, (json) => CatalogServiceSchema.parse(json));
    },
    onSuccess: (service) => {
      queryClient.invalidateQueries({ queryKey: ["catalog-services"] });
      queryClient.invalidateQueries({ queryKey: ["catalog-service", String(service.id)] });
    },
  });
}
