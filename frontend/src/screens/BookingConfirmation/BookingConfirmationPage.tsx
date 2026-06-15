import { useBookingConfirmationPage } from "./hooks/useBookingConfirmationPage";
import BookingConfirmationView from "./BookingConfirmationView";

export default function BookingConfirmationPage() {
  return <BookingConfirmationView {...useBookingConfirmationPage()} />;
}
