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
