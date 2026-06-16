import { useLoginPage } from "./hooks/useLoginPage";
import LoginView from "./LoginView";

export default function LoginPage() {
  return <LoginView {...useLoginPage()} />;
}
