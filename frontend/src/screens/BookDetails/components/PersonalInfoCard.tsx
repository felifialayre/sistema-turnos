import { usePersonalInfoCard } from "./hooks/usePersonalInfoCard";
import PersonalInfoCardView from "./PersonalInfoCardView";

export default function PersonalInfoCard() {
  return <PersonalInfoCardView {...usePersonalInfoCard()} />;
}
