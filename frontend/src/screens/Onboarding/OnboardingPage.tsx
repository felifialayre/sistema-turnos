import { useOnboardingPage } from "./hooks/useOnboardingPage";
import OnboardingView from "./OnboardingView";

export default function OnboardingPage() {
  return <OnboardingView {...useOnboardingPage()} />;
}
