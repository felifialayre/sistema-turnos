import { useMockMercadoPagoPage } from "./hooks/useMockMercadoPagoPage";
import MockMercadoPagoView from "./MockMercadoPagoView";

export default function MockMercadoPagoPage() {
  return <MockMercadoPagoView {...useMockMercadoPagoPage()} />;
}
