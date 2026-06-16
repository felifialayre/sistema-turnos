import { useBookSchedulePage } from "./hooks/useBookSchedulePage";
import BookScheduleView from "./BookScheduleView";

export default function BookSchedulePage() {
  return <BookScheduleView {...useBookSchedulePage()} />;
}
