import { useServicesPage } from "./hooks/useServicesPage";
import ServicesView from "./ServicesView";

export default function ServicesPage() {
  return <ServicesView {...useServicesPage()} />;
}
