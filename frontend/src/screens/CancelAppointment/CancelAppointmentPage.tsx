import { useCancelAppointmentPage } from "./hooks/useCancelAppointmentPage";
import CancelAppointmentView from "./CancelAppointmentView";

export default function CancelAppointmentPage() {
  return <CancelAppointmentView {...useCancelAppointmentPage()} />;
}
