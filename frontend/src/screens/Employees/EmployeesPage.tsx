import { useEmployeesPage } from "./hooks/useEmployeesPage";
import EmployeesView from "./EmployeesView";

export default function EmployeesPage() {
  return <EmployeesView {...useEmployeesPage()} />;
}