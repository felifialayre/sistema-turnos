import { usePaymentPage } from "./hooks/usePaymentPage";
import PaymentView from "./PaymentView";

export default function PaymentPage() {
  return <PaymentView {...usePaymentPage()} />;
}
