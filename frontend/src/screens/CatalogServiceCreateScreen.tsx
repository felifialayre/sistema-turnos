import { useCallback } from "react";
import { useLocation } from "wouter";

import { CatalogServiceForm } from "@/components/CatalogServiceForm/CatalogServiceForm";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { CatalogServiceUpdateRequest } from "@/models/CatalogService";
import { useCatalogServiceCreate } from "@/services/CatalogServiceServices";

export const CatalogServiceCreateScreen = () => {
  const { mutate, error } = useCatalogServiceCreate();
  const [, navigate] = useLocation();

  const onSubmit = useCallback(
    async ({ active, ...data }: CatalogServiceUpdateRequest) => {
      void active;
      mutate(data, {
        onSuccess: (response) => navigate(`/catalog-services/${response.id}/edit`),
      });
    },
    [mutate, navigate],
  );

  return (
    <CommonLayout>
      <CatalogServiceForm
        title="Create a catalog service"
        defaultValues={{ name: "", durationMinutes: 30, price: "0.00", active: true }}
        onSubmit={onSubmit}
        submitError={error}
      />
    </CommonLayout>
  );
};
