export interface PublicBookingProvider {
  slug: string;
  name: string;
  rubro: string;
  publicBookingUrl?: string;
  activeServicesCount: number;
  services: Array<{
    id: number;
    name: string;
    durationMinutes: number;
    price: string;
    depositRequired?: boolean;
    depositPercentage?: string | null;
    depositAmount?: string | null;
  }>;
}

const KEY = "turnosapp_public_booking_provider";

export function savePublicBookingProvider(provider: PublicBookingProvider) {
  localStorage.setItem(KEY, JSON.stringify(provider));
}

export function readPublicBookingProvider(): PublicBookingProvider | null {
  try {
    const raw = localStorage.getItem(KEY);
    return raw ? (JSON.parse(raw) as PublicBookingProvider) : null;
  } catch {
    return null;
  }
}
