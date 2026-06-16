import { useClientProfilePage } from "./hooks/useClientProfilePage";
import ClientProfileView from "./ClientProfileView";

export default function ClientProfilePage() {
  return <ClientProfileView {...useClientProfilePage()} />;
}
