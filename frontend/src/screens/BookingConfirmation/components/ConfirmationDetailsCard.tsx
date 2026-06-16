import { useConfirmationDetailsCard } from "./hooks/useConfirmationDetailsCard";
import ConfirmationDetailsCardView from "./ConfirmationDetailsCardView";

export default function ConfirmationDetailsCard() {
  return <ConfirmationDetailsCardView {...useConfirmationDetailsCard()} />;
}
