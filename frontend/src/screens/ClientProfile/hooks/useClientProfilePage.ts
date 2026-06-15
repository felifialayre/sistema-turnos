import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

export function useClientProfilePage() {
  const provider = readPublicBookingProvider();
  const backTo = provider?.slug ? `/p/${provider.slug}` : "/";
  return { backTo };
}

export type UseClientProfilePageReturn = ReturnType<typeof useClientProfilePage>;
