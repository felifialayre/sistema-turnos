import { Navigate, Route, Routes } from "react-router-dom";

import AppLayout from "@/components/Layout/AppLayout";
import { useAuth } from "@/models/auth/AuthContext";
import { UserRole } from "@/models/enums";
import ProtectedRoute from "@/models/auth/ProtectedRoute";
import ClientProtectedRoute from "@/models/auth/ClientProtectedRoute";

import DashboardPage from "@/screens/Dashboard/DashboardPage";
import EmailConfirmedPage from "@/screens/EmailConfirmed/EmailConfirmedPage";
import LoginPage from "@/screens/Login/LoginPage";
import SignupPage from "@/screens/Signup/SignupPage";
import ServicesPage from "@/screens/Services/ServicesPage";
import EmployeesPage from "@/screens/Employees/EmployeesPage";
import WorkdayPage from "@/screens/Jornada/JornadaPage";
import AgendaPage from "@/screens/Agenda/AgendaPage";
import ClientsPage from "@/screens/Clients/ClientsPage";
import NotificationsPage from "@/screens/Notifications/NotificationsPage";
import TelegramPage from "@/screens/Telegram/TelegramPage";

import PublicHome from "@/screens/PublicHome/PublicHomePage";
import ClientLogin from "@/screens/ClientLogin/ClientLoginPage";
import ClientSignup from "@/screens/ClientSignup/ClientSignupPage";
import BookService from "@/screens/BookService/BookServicePage";
import BookEmployee from "@/screens/BookEmployee/BookEmployeePage";
import BookSchedule from "@/screens/BookSchedule/BookSchedulePage";
import BookDetails from "@/screens/BookDetails/BookDetailsPage";
import Payment from "@/screens/Payment/PaymentPage";
import MockMercadoPago from "@/screens/MockMercadoPago/MockMercadoPagoPage";
import BookingConfirmation from "@/screens/BookingConfirmation/BookingConfirmationPage";
import MyAppointments from "@/screens/MyAppointments/MyAppointmentsPage";
import ClientProfile from "@/screens/ClientProfile/ClientProfilePage";
import CancelAppointmentPage from "@/screens/CancelAppointment/CancelAppointmentPage";
import ProviderNotFoundPage from "@/screens/ProviderNotFound/ProviderNotFoundPage";
import OnboardingPage from "@/screens/Onboarding/OnboardingPage";
import ProviderProfilePage from "@/screens/ProviderProfile/ProviderProfilePage";
import ForgotPasswordPage from "@/screens/ForgotPassword/ForgotPasswordPage";
import ResetPasswordPage from "@/screens/ResetPassword/ResetPasswordPage";
import ClientForgotPasswordPage from "@/screens/ClientForgotPassword/ClientForgotPasswordPage";
import ClientResetPasswordPage from "@/screens/ClientResetPassword/ClientResetPasswordPage";

function PublicOnly({ children }: { children: React.ReactNode }) {
  const { user } = useAuth();
  if (user && user.role === UserRole.ADMIN) return <Navigate to="/" replace />;
  return <>{children}</>;
}

export default function Navigation() {
  return (
    <Routes>
      {/* Admin auth */}
      <Route
        path="/login"
        element={
          <PublicOnly>
            <LoginPage />
          </PublicOnly>
        }
      />
      <Route
        path="/signup"
        element={
          <PublicOnly>
            <SignupPage />
          </PublicOnly>
        }
      />
      <Route path="/email-confirmed" element={<EmailConfirmedPage />} />

      {/* Client public flow */}
      <Route path="/p/:slug" element={<PublicHome />} />
      <Route path="/reservar/:slug" element={<PublicHome />} />
      <Route path="/reservar" element={<Navigate to="/reservar/servicio" replace />} />
      <Route path="/cliente/login" element={<ClientLogin />} />
      <Route path="/cliente/registro" element={<ClientSignup />} />
      <Route path="/cliente/perfil" element={<ClientProtectedRoute><ClientProfile /></ClientProtectedRoute>} />
      <Route path="/forgot-password" element={<ForgotPasswordPage />} />
      <Route path="/reset-password" element={<ResetPasswordPage />} />
      <Route path="/cliente/forgot-password" element={<ClientForgotPasswordPage />} />
      <Route path="/cliente/reset-password" element={<ClientResetPasswordPage />} />
      <Route path="/reservar/servicio" element={<ClientProtectedRoute><BookService /></ClientProtectedRoute>} />
      <Route path="/reservar/empleado" element={<ClientProtectedRoute><BookEmployee /></ClientProtectedRoute>} />
      <Route path="/reservar/horario" element={<ClientProtectedRoute><BookSchedule /></ClientProtectedRoute>} />
      <Route path="/reservar/datos" element={<ClientProtectedRoute><BookDetails /></ClientProtectedRoute>} />
      <Route path="/pago" element={<ClientProtectedRoute><Payment /></ClientProtectedRoute>} />
      <Route path="/pago/mercado-pago" element={<ClientProtectedRoute><MockMercadoPago /></ClientProtectedRoute>} />
      <Route path="/reserva/confirmada" element={<ClientProtectedRoute><BookingConfirmation /></ClientProtectedRoute>} />
      <Route path="/mis-turnos" element={<ClientProtectedRoute><MyAppointments /></ClientProtectedRoute>} />
      <Route path="/turno/cancelar/:id" element={<CancelAppointmentPage />} />
      <Route path="/prestador/no-encontrado" element={<ProviderNotFoundPage />} />

      {/* Admin protected */}
      <Route
        element={
          <ProtectedRoute>
            <AppLayout />
          </ProtectedRoute>
        }
      >
        <Route path="/" element={<DashboardPage />} />
        <Route path="/agenda" element={<AgendaPage />} />
        <Route path="/servicios" element={<ServicesPage />} />
        <Route path="/empleados" element={<EmployeesPage />} />
        <Route path="/jornada" element={<WorkdayPage />} />
        <Route path="/clientes" element={<ClientsPage />} />
        <Route path="/notificaciones" element={<NotificationsPage />} />
        <Route path="/telegram" element={<TelegramPage />} />
        <Route path="/perfil" element={<ProviderProfilePage />} />
      </Route>
      
      <Route
        path="/onboarding"
        element={
          <ProtectedRoute>
            <OnboardingPage />
          </ProtectedRoute>
        }
      />

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
