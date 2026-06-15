import { useClientSignupForm } from "./hooks/useClientSignupForm";
import ClientSignupFormView from "./ClientSignupFormView";

export default function ClientSignupForm() {
  return <ClientSignupFormView {...useClientSignupForm()} />;
}
