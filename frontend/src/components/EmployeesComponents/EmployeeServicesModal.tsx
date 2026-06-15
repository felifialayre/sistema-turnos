import type { Employee, EmployeeServiceRemovalImpact, Service } from "@/services/types";

import { useEmployeeServicesModal } from "./hooks/useEmployeeServicesModal";
import { EmployeeServicesModalView } from "./EmployeeServicesModalView";

interface Props {
  employee: Employee | null;
  services: Service[];
  assignedIds: Set<string>;
  loading: boolean;
  saving: boolean;
  checkingImpact: boolean;
  error: string | null;
  removalImpact: { serviceId: string; impact: EmployeeServiceRemovalImpact } | null;
  onClose: () => void;
  onToggle: (id: string) => void;
  onConfirmRemoval: () => void;
  onCancelRemoval: () => void;
  onSave: () => void;
}

export function EmployeeServicesModal(props: Props) {
  const pagination = useEmployeeServicesModal(props.employee, props.services);
  return <EmployeeServicesModalView {...props} {...pagination} />;
}
