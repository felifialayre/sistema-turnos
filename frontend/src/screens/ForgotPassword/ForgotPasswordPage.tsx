import { useForgotPasswordPage } from "./hooks/useForgotPasswordPage";
import ForgotPasswordView from "./ForgotPasswordView";

export default function ForgotPasswordPage() {
  return <ForgotPasswordView {...useForgotPasswordPage("/login")} />;
}