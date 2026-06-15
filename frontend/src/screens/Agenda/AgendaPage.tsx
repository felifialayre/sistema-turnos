import { useAgendaPage } from "./hooks/useAgendaPage";
import AgendaView from "./AgendaView";

export default function AgendaPage() {
  return <AgendaView {...useAgendaPage()} />;
}
