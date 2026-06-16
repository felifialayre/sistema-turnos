import { useBookServicePage } from "./hooks/useBookServicePage";
import BookServiceView from "./BookServiceView";

export default function BookServicePage() {
  return <BookServiceView {...useBookServicePage()} />;
}
