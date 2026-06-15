import { useResetPasswordPage } from "./hooks/useResetPasswordPage";
import ResetPasswordView from "./ResetPasswordView";

export default function ResetPasswordPage() {
  return <ResetPasswordView {...useResetPasswordPage("/login", "/forgot-password")} />;
}