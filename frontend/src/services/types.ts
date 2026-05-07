export interface Service {
  id: string;
  name: string;
  durationMinutes: number;
  price: number;
  active: boolean;
}

export interface Employee {
  id: string;
  name: string;
  role: string;
  contact: string;
  active: boolean;
}

export interface Appointment {
  id: string;
  clientName: string;
  serviceName: string;
  date: string;            // ISO date
  time: string;            // "HH:mm"
  status: "confirmado" | "pendiente" | "cancelado";
}

export interface Client {
  id: string;
  name: string;
  email: string;
  phone: string;
  visits: number;
  lastVisit?: string;
}

export interface AppNotification {
  id: string;
  title: string;
  body: string;
  date: string;
  read: boolean;
  type: "turno" | "cliente" | "sistema";
}