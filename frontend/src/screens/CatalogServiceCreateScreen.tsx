import { useCallback } from "react";
import { useLocation } from "wouter";

import { CatalogServiceForm } from "@/components/CatalogServiceForm/CatalogServiceForm";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { CatalogServiceUpdateRequest } from "@/models/CatalogService";
import { useCatalogServiceCreate } from "@/services/CatalogServiceServices";
import { useUserRole } from "@/services/TokenContext";

export const CatalogServiceCreateScreen = () => {
  const { mutate, error } = useCatalogServiceCreate();
  const [, navigate] = useLocation();
  const canManageServices = useUserRole() === "ADMIN";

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
      {canManageServices ? (
        <CatalogServiceForm
          title="Create a catalog service"
          defaultValues={{ name: "", durationMinutes: 30, price: "", active: true }}
          onSubmit={onSubmit}
          submitError={error}
        />
      ) : (
        "Only admins can manage catalog services"
      )}
    </CommonLayout>
  );
};
