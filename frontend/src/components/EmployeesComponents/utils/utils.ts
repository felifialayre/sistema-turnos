export interface FormState {
  name: string;
  lastName: string;
  role: string;
  phone: string;
  email: string;
}

export const emptyForm: FormState = { name: "", lastName: "", role: "", phone: "", email: "" };

export const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
export const phonePattern = /^\+?[0-9][0-9\s().-]{6,19}$/;

export const dayLabels = [
  "Lunes",
  "Martes",
  "Miércoles",
  "Jueves",
  "Viernes",
  "Sábado",
  "Domingo",
];

export function isValidContact(contact: string) {
  return emailPattern.test(contact) || phonePattern.test(contact);
}

export function formatDate(date: string) {
  return new Date(`${date}T12:00:00`).toLocaleDateString("es-AR", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  });
}

export function getErrorMessage(err: unknown, fallback: string) {
  return err instanceof Error ? err.message : fallback;
}
