import { useCallback } from "react";

import { CatalogServiceList } from "@/components/CatalogServiceList/CatalogServiceList";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { useCatalogServiceList, useCatalogServiceUpdate } from "@/services/CatalogServiceServices";

export const CatalogServiceListScreen = () => {
  const catalogServices = useCatalogServiceList();
  const { mutate, error, isPending, variables } = useCatalogServiceUpdate();

  const onDeactivate = useCallback(
    (id: number) => {
      mutate({ id, data: { active: false } });
    },
    [mutate],
  );

  return (
    <CommonLayout>
      {catalogServices.isLoading ? (
        "Loading..."
      ) : !catalogServices.data ? (
        "Data load failed"
      ) : (
        <CatalogServiceList
          services={catalogServices.data}
          onDeactivate={onDeactivate}
          deactivatingId={isPending ? variables?.id : undefined}
          deactivateError={error}
        />
      )}
    </CommonLayout>
  );
};
