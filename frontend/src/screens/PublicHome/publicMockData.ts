export interface PublicService {
  id: string;
  name: string;
  durationMin: number;
  price: string;
  staffLabel?: string;
  depositLabel?: string;
}

export const MOCK_SERVICES: PublicService[] = [
  { id: "corte", name: "Corte de pelo", durationMin: 30, price: "$3.500", staffLabel: "Cualquier empleado", depositLabel: "Seña 30%" },
  { id: "color", name: "Coloración", durationMin: 90, price: "$12.000", staffLabel: "Especialista" },
  { id: "mani", name: "Manicura", durationMin: 45, price: "$5.500" },
  { id: "peinado", name: "Peinado", durationMin: 60, price: "$7.000" },
  { id: "tratamiento", name: "Tratamiento capilar", durationMin: 60, price: "$8.500" },
  { id: "pedi", name: "Pedicura", durationMin: 50, price: "$6.000" },
];

export interface PublicEmployee {
  id: string;
  name: string;
  initials: string;
  description: string;
  avatarBg?: string;
  avatarColor?: string;
}

export const MOCK_EMPLOYEES: PublicEmployee[] = [
  { id: "any", name: "Cualquier empleado disponible", initials: "★", description: "El sistema asigna automáticamente el primero disponible", avatarBg: "var(--pt-teal)", avatarColor: "white" },
  { id: "carla", name: "Carla López", initials: "CL", description: "Especialista en coloración · Lun–Vie 09:00–18:00" },
  { id: "marcos", name: "Marcos García", initials: "MG", description: "Estilista · Lun–Sáb 09:00–16:00", avatarBg: "#e8edf5", avatarColor: "#5a7aaa" },
  { id: "laura", name: "Laura Pérez", initials: "LP", description: "Manicura y pedicura · Mar–Sáb 10:00–17:00", avatarBg: "#f3e8f5", avatarColor: "#8a4aaa" },
];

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

export const MOCK_APPOINTMENTS: PublicAppointment[] = [
  {
    id: "a1",
    serviceName: "Corte de pelo",
    date: "Martes 13 de mayo",
    time: "09:00 – 09:30",
    employee: "Carla López",
    venue: "Iramos Estética",
    paymentLine: "Seña pagada $1.050 · Resto $2.450 al llegar",
    paymentTone: "success",
    statusLabel: "Próximo",
    statusTone: "teal",
  },
  {
    id: "a2",
    serviceName: "Manicura",
    date: "Viernes 16 de mayo",
    time: "14:00 – 14:45",
    employee: "Laura Pérez",
    venue: "Iramos Estética",
    paymentLine: "Sin seña · Pago al llegar",
    paymentTone: "muted",
    statusLabel: "Pendiente",
    statusTone: "gray",
  },
];
