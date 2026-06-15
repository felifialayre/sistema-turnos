import { useMyAppointmentsPage } from "./hooks/useMyAppointmentsPage";
import MyAppointmentsView from "./MyAppointmentsView";

export default function MyAppointmentsPage() {
  return <MyAppointmentsView {...useMyAppointmentsPage()} />;
}
