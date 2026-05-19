import AuthSplitLayout from "@/components/PublicLayout/AuthSplitLayout";

import ClientSignupForm from "./components/ClientSignupForm";
import SignupBrandingSide from "./components/SignupBrandingSide";

export default function ClientSignupPage() {
  return (
    <AuthSplitLayout side={<SignupBrandingSide />}>
      <ClientSignupForm />
    </AuthSplitLayout>
  );
}
