import { useNotificationsPage } from "./hooks/useNotificationsPage";
import NotificationsView from "./NotificationsView";

export default function NotificationsPage() {
  return <NotificationsView {...useNotificationsPage()} />;
}
