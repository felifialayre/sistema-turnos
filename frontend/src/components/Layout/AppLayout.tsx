import { useAppLayout } from "./hooks/useAppLayout";
import AppLayoutView from "./AppLayoutView";

export default function AppLayout() {
  return <AppLayoutView {...useAppLayout()} />;
}
