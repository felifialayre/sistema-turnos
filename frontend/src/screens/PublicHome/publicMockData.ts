export interface PublicService {
  id: string;
  name: string;
  durationMin: number;
  price: string;
  staffLabel?: string;
  depositLabel?: string;
}

export interface PublicAppointment {
  id: string;
  serviceName: string;
  date: string;
  time: string;
  employee: string;
  venue: string;
  paymentLine: string;
  paymentTone: "success" | "muted";
  statusLabel: string;
  statusTone: "teal" | "gray";
  past?: boolean;
}
