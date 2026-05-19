import AuthSplitLayout from "@/components/PublicLayout/AuthSplitLayout";
import PublicShell from "@/components/PublicLayout/PublicShell";

import ClientLoginForm from "./components/ClientLoginForm";
import LoginBrandingSide from "./components/LoginBrandingSide";

export default function ClientLoginPage() {
  return (
    <PublicShell>
      <AuthSplitLayout side={<LoginBrandingSide />}>
        <ClientLoginForm />
      </AuthSplitLayout>
    </PublicShell>
  );
}
