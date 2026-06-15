import { useProviderProfilePage } from "./hooks/useProviderProfilePage";
import ProviderProfileView from "./ProviderProfileView";

export default function ProviderProfilePage() {
  return <ProviderProfileView {...useProviderProfilePage()} />;
}
