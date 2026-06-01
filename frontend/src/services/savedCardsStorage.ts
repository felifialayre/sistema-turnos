export interface SavedCard {
  id: string;
  last4: string;
  holderName: string;
  expiry: string;
  cvvHash: string;
  savedAt: string;
}

const KEY = "turnosapp_saved_cards";

async function sha256(text: string): Promise<string> {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return Array.from(new Uint8Array(buf))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

export async function hashCvv(cvv: string): Promise<string> {
  return sha256(cvv.trim());
}

export async function cvvMatchesCard(card: SavedCard, cvv: string): Promise<boolean> {
  const hash = await sha256(cvv.trim());
  return hash === card.cvvHash;
}

export function getSavedCards(): SavedCard[] {
  try {
    const raw = localStorage.getItem(KEY);
    return raw ? (JSON.parse(raw) as SavedCard[]) : [];
  } catch {
    return [];
  }
}

export async function saveCard(params: {
  cardNumber: string;
  holderName: string;
  expiry: string;
  cvv: string;
}): Promise<SavedCard> {
  const cards = getSavedCards();
  const last4 = params.cardNumber.slice(-4);

  const existing = cards.find((c) => c.last4 === last4 && c.expiry === params.expiry);
  const cvvHash = await hashCvv(params.cvv);

  if (existing) {
    existing.cvvHash = cvvHash;
    existing.holderName = params.holderName.trim().toUpperCase();
    existing.savedAt = new Date().toISOString();
    localStorage.setItem(KEY, JSON.stringify(cards));
    return existing;
  }

  const newCard: SavedCard = {
    id: crypto.randomUUID(),
    last4,
    holderName: params.holderName.trim().toUpperCase(),
    expiry: params.expiry,
    cvvHash,
    savedAt: new Date().toISOString(),
  };
  localStorage.setItem(KEY, JSON.stringify([...cards, newCard]));
  return newCard;
}

export function deleteCard(id: string) {
  const cards = getSavedCards().filter((c) => c.id !== id);
  localStorage.setItem(KEY, JSON.stringify(cards));
}
