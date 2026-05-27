import AuthSplitLayout from "@/components/PublicLayout/AuthSplitLayout";

import ClientLoginForm from "./components/ClientLoginForm";
import LoginBrandingSide from "./components/LoginBrandingSide";

export default function ClientLoginPage() {
  return (
    <AuthSplitLayout side={<LoginBrandingSide />}>
      <ClientLoginForm />
    </AuthSplitLayout>
  );
}
