import { usePaymentOptionsCard } from "./hooks/usePaymentOptionsCard";
import PaymentOptionsCardView from "./PaymentOptionsCardView";

export default function PaymentOptionsCard() {
  return <PaymentOptionsCardView {...usePaymentOptionsCard()} />;
}
