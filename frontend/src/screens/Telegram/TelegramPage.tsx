import { useTelegramPage } from "./hooks/useTelegramPage";
import TelegramView from "./TelegramView";

export default function TelegramPage() {
  return <TelegramView {...useTelegramPage()} />;
}
