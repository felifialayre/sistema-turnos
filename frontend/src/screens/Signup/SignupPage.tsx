import { useSignupPage } from "./hooks/useSignupPage";
import SignupView from "./SignupView";

export default function SignupPage() {
  return <SignupView {...useSignupPage()} />;
}
