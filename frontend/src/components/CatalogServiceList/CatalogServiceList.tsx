import { Link } from "wouter";

import { CatalogService } from "@/models/CatalogService";

type Props = {
  services: CatalogService[];
  onDeactivate: (id: number) => void;
  deactivatingId?: number;
  deactivateError: Error | null;
  canManageServices: boolean;
};

export const CatalogServiceList = ({
  services,
  onDeactivate,
  deactivatingId,
  deactivateError,
  canManageServices,
}: Props) => {
  return (
    <>
      <h1>Catalog services</h1>
      {canManageServices && <Link href="/catalog-services/new">Add a new service</Link>}
      {deactivateError && <p>{deactivateError.message}</p>}
      <table>
        <thead>
          <tr>
            <th>Name</th>
            <th>Duration</th>
            <th>Price</th>
            <th>Status</th>
            {canManageServices && <th>Actions</th>}
          </tr>
        </thead>
        <tbody>
          {services.map((service) => (
            <CatalogServiceLine
              key={service.id}
              service={service}
              onDeactivate={onDeactivate}
              isDeactivating={deactivatingId === service.id}
              canManageServices={canManageServices}
            />
          ))}
        </tbody>
      </table>
    </>
  );
};

const CatalogServiceLine = ({
  service,
  onDeactivate,
  isDeactivating,
  canManageServices,
}: {
  service: CatalogService;
  onDeactivate: (id: number) => void;
  isDeactivating: boolean;
  canManageServices: boolean;
}) => {
  return (
    <tr>
      <td>{service.name}</td>
      <td>{service.durationMinutes} min</td>
      <td>${service.price}</td>
      <td>{service.active ? "Active" : "Inactive"}</td>
      {canManageServices && (
        <td>
          <Link href={`/catalog-services/${service.id}/edit`}>Edit</Link>
          {service.active && (
            <button disabled={isDeactivating} onClick={() => onDeactivate(service.id)}>
              {isDeactivating ? "Deactivating..." : "Deactivate"}
            </button>
          )}
        </td>
      )}
    </tr>
  );
};
