import { useState } from "react";

import { readPublicBookingProvider } from "@/screens/PublicHome/publicBookingStorage";

export function useBookingConfirmationPage() {
  const [hoverBack, setHoverBack] = useState(false);
  const provider = readPublicBookingProvider();
  const backTo = provider?.slug ? `/p/${provider.slug}` : "/";
  return { hoverBack, setHoverBack, backTo };
}

export type UseBookingConfirmationPageReturn = ReturnType<typeof useBookingConfirmationPage>;
