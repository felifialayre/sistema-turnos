import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { Login } from "@/components/Login/Login";
import { useLogin } from "@/services/UserServices";

export const LoginScreen = () => {
  const { mutate, error } = useLogin();

  const errorMessage = (error as any)?.response?.data || error?.message;
  const displayError = errorMessage ? new Error(errorMessage) : null;
  
  return (
    <CommonLayout>
      <Login onSubmit={mutate} submitError={displayError} />
    </CommonLayout>
  );
};
