import { useBookEmployeePage } from "./hooks/useBookEmployeePage";
import BookEmployeeView from "./BookEmployeeView";

export default function BookEmployeePage() {
  return <BookEmployeeView {...useBookEmployeePage()} />;
}