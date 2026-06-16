import { useForgotPasswordPage } from "../ForgotPassword/hooks/useForgotPasswordPage";
import ForgotPasswordView from "../ForgotPassword/ForgotPasswordView";

export default function ClientForgotPasswordPage() {
  return <ForgotPasswordView {...useForgotPasswordPage("/cliente/login")} />;
}