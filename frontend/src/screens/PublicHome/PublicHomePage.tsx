import { usePublicHomePage } from "./hooks/usePublicHomePage";
import PublicHomeView from "./PublicHomeView";

export default function PublicHomePage() {
  return <PublicHomeView {...usePublicHomePage()} />;
}
