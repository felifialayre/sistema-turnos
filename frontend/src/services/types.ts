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

export interface EmployeeServiceRemovalImpact {
  affectedFutureAppointments: number;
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
