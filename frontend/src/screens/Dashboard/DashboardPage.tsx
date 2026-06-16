import { useDashboardPage } from "./hooks/useDashboardPage";
import DashboardView from "./DashboardView";

export default function DashboardPage() {
  return <DashboardView {...useDashboardPage()} />;
}
