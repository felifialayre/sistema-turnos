export function validateCardNumber(v: string): string | null {
  if (!v) return "Requerido";
  if (v.length !== 16) return "16 dígitos";
  return null;
}

export function validateCardName(v: string): string | null {
  if (!v.trim()) return "Requerido";
  if (v.trim().length < 3) return "Nombre muy corto";
  return null;
}

export function validateExpiry(v: string): string | null {
  if (!v) return "Requerido";
  if (!/^\d{2}\/\d{2}$/.test(v)) return "Formato MM/AA";
  const [mm, yy] = v.split("/").map(Number);
  if (mm < 1 || mm > 12) return "Mes inválido";
  const now = new Date();
  const expYear = 2000 + yy;
  if (expYear < now.getFullYear() || (expYear === now.getFullYear() && mm < now.getMonth() + 1))
    return "Tarjeta vencida";
  return null;
}

export function validateCvv(v: string): string | null {
  if (!v) return "Requerido";
  if (v.length !== 3) return "3 dígitos";
  return null;
}
