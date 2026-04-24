import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { useAppForm } from "@/config/use-app-form";
import { SignupRequestSchema } from "@/models/Login";
import { useSignup } from "@/services/UserServices";
import { useLocation } from "wouter";

export const SignupScreen = () => {
  const { mutate, error } = useSignup();
  const [, setLocation] = useLocation();

  const formData = useAppForm({
    defaultValues: {
      username: "",
      email: "",
      nombre: "",
      rubro: "",
      password: "",
      role: "USER",
    },
    validators: {
      onChange: SignupRequestSchema,
    },
    onSubmit: async ({ value }) => {
      // Usamos el email como username para no pedirle al prestador que invente uno
      const payload = { ...value, username: value.email };
      
      mutate(payload, {
        onSuccess: () => {
          setLocation("/onboarding"); //  Redireccion automatica al onboarding
        }
      });
    },      
  });
  const errorMessage = (error as any)?.response?.data || error?.message;
  return (
    <CommonLayout>
      <h1>Registro de Prestador</h1>
      <formData.AppForm>
        <formData.FormContainer extraError={errorMessage}>
          
          <formData.AppField 
            name="nombre" 
            children={(field) => <field.TextField label="Nombre Completo" />} 
          />
          
          <formData.AppField 
            name="rubro" 
            children={(field) => <field.TextField label="Rubro (ej. Psicología, Peluquería)" />} 
          />
          
          <formData.AppField 
            name="email" 
            children={(field) => <field.TextField label="Correo Electrónico" />} 
          />
          
          <formData.AppField 
            name="password" 
            children={(field) => <field.PasswordField label="Contraseña" />} 
          />

        </formData.FormContainer>
      </formData.AppForm>
    </CommonLayout>
  );
};
