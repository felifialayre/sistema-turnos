import { useCallback } from "react";
import { useLocation } from "wouter";

import { CatalogServiceForm } from "@/components/CatalogServiceForm/CatalogServiceForm";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { CatalogServiceUpdateRequest } from "@/models/CatalogService";
import { useCatalogService, useCatalogServiceUpdate } from "@/services/CatalogServiceServices";

export const CatalogServiceEditScreen = ({ id }: { id: string }) => {
  const catalogService = useCatalogService(id);
  const { mutate, error } = useCatalogServiceUpdate();
  const [, navigate] = useLocation();

  const onSubmit = useCallback(
    async (data: CatalogServiceUpdateRequest) => {
      mutate(
        { id: Number(id), data },
        {
          onSuccess: () => navigate("/catalog-services"),
        },
      );
    },
    [id, mutate, navigate],
  );

  return (
    <CommonLayout>
      {catalogService.isLoading ? (
        "Loading..."
      ) : !catalogService.data ? (
        "Data load failed"
      ) : (
        <CatalogServiceForm
          title="Edit catalog service"
          defaultValues={{
            name: catalogService.data.name,
            durationMinutes: catalogService.data.durationMinutes,
            price: catalogService.data.price,
            active: catalogService.data.active,
          }}
          onSubmit={onSubmit}
          submitError={error}
          showActiveField
        />
      )}
    </CommonLayout>
  );
};
