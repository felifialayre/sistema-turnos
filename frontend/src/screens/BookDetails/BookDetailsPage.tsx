import { useBookDetailsPage } from "./hooks/useBookDetailsPage";
import BookDetailsView from "./BookDetailsView";

export default function BookDetailsPage() {
  return <BookDetailsView {...useBookDetailsPage()} />;
}
