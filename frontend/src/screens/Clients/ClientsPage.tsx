import { useClientsPage } from "./hooks/useClientsPage";
import ClientsView from "./ClientsView";

export default function ClientsPage() {
  return <ClientsView {...useClientsPage()} />;
}
