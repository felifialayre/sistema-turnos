import { useResetPasswordPage } from "../ResetPassword/hooks/useResetPasswordPage";
import ResetPasswordView from "../ResetPassword/ResetPasswordView";

export default function ClientResetPasswordPage() {
  return <ResetPasswordView {...useResetPasswordPage("/cliente/login", "/cliente/forgot-password")} />;
}