import AuthSplitLayout from "@/components/PublicLayout/AuthSplitLayout";
import PublicShell from "@/components/PublicLayout/PublicShell";

import ClientSignupForm from "./components/ClientSignupForm";
import SignupBrandingSide from "./components/SignupBrandingSide";

export default function ClientSignupPage() {
  return (
    <PublicShell>
      <AuthSplitLayout side={<SignupBrandingSide />}>
        <ClientSignupForm />
      </AuthSplitLayout>
    </PublicShell>
  );
}
