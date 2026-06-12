export interface Service {
  id: string;
  name: string;
  durationMinutes: number;
  price: number;
  active: boolean;
  depositRequired: boolean;
  depositPercentage: string | null;
  depositRefundable: boolean | null;
  depositAmount: string | null;
  cancellationWindowHours: number | null;
}
 
export interface Employee {
  id: string;
  name: string;
  lastName: string | null;
  role: string;
  phone: string | null;
  email: string | null;
  active: boolean;
  providerProfile: boolean;
}

export interface EmployeeServiceRemovalImpact {
  affectedFutureAppointments: number;
}

export interface EmployeeAvailabilityConfig {
  id: number | null;
  dayOfWeek: number;
  active: boolean;
  startTime: string;
  endTime: string;
  hasBreak: boolean;
  breakStartTime: string;
  breakEndTime: string;
}

export interface EmployeeAvailabilityImpactAppointment {
  id: number;
  catalogServiceId: number;
  serviceName: string;
  employeeId: number | null;
  employeeName: string | null;
  date: string;
  startTime: string;
  endTime: string;
  clientName: string;
  clientLastName: string | null;
  clientEmail: string | null;
  clientPhone: string | null;
  internalNote: string | null;
  createdManually: boolean;
}

export interface EmployeeAvailabilityImpact {
  affectedFutureAppointments: number;
  appointmentsOutsideAvailability: EmployeeAvailabilityImpactAppointment[];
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
  type: "turno" | "cliente" | "sistema" | "transfer_pending";
  appointmentId?: number | null;
  actionRequired?: boolean;
  hasTransferReceipt: boolean;
}