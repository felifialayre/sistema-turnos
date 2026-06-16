import { useEffect, useState } from "react";

import { useClientAuth } from "@/models/auth/AuthContext";
import { savePublicBookingDraft } from "@/screens/PublicHome/publicBookingStorage";

export function formatPhone(value: string): string {
  const digits = value.replace(/\D/g, "");
  if (digits.length <= 2) return digits;
  if (digits.length <= 6) return `${digits.slice(0, 2)} ${digits.slice(2)}`;
  return `${digits.slice(0, 2)} ${digits.slice(2, 6)}-${digits.slice(6, 10)}`;
}

export function usePersonalInfoCard() {
  const { user: clientUser } = useClientAuth();

  const nombre = clientUser?.nombre?.split(" ")[0] ?? "";
  const apellido = clientUser?.nombre?.split(" ").slice(1).join(" ") ?? "";
  const email = clientUser?.username ?? "";
  const isClientLoggedIn = Boolean(clientUser);

  const [clientName, setClientName] = useState(nombre);
  const [clientLastName, setClientLastName] = useState(apellido);
  const [clientEmail, setClientEmail] = useState(email);
  const [clientPhone, setClientPhone] = useState("");

  useEffect(() => {
    savePublicBookingDraft({ clientName: nombre, clientLastName: apellido, clientEmail: email, clientPhone: "" });
  }, [nombre, apellido, email]);

  return {
    clientName, setClientName,
    clientLastName, setClientLastName,
    clientEmail, setClientEmail,
    clientPhone, setClientPhone,
    isClientLoggedIn,
  };
}

export type UsePersonalInfoCardReturn = ReturnType<typeof usePersonalInfoCard>;
