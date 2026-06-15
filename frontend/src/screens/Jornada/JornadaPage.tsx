import { useJornadaPage } from "./hooks/useJornadaPage";
import JornadaView from "./JornadaView";

export default function JornadaPage() {
  return <JornadaView {...useJornadaPage()} />;
}
