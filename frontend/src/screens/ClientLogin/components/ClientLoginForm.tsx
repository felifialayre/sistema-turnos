import { useClientLoginForm } from "./hooks/useClientLoginForm";
import ClientLoginFormView from "./ClientLoginFormView";

export default function ClientLoginForm() {
  return <ClientLoginFormView {...useClientLoginForm()} />;
}
