import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { Login } from "@/components/Login/Login";
import { useLogin } from "@/services/UserServices";

export const LoginScreen = () => {
  const { mutate, error } = useLogin();
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  const errorMessage = (error as any)?.response?.data || error?.message;
  const displayError = errorMessage ? new Error(errorMessage) : null;
  
  return (
    <CommonLayout>
      <Login onSubmit={mutate} submitError={displayError} />
    </CommonLayout>
  );
};
