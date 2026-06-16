import { useEmailConfirmedPage } from "./hooks/useEmailConfirmedPage";
import EmailConfirmedView from "./EmailConfirmedView";

export default function EmailConfirmedPage() {
  return <EmailConfirmedView {...useEmailConfirmedPage()} />;
}