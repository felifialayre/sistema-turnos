import { useState } from "react";

import { useClientAuth as useAuth } from "@/models/auth/AuthContext";
import { type Appointment } from "@/services/appointmentsApi";

import { type AppointmentsTab } from "../components/AppointmentsTabs";
import { useMyAppointments } from "./useMyAppointments";

export const PAGE_SIZE = 5;

export function useMyAppointmentsPage() {
  const { user } = useAuth();
  const [tab, setTab] = useState<AppointmentsTab>("upcoming");
  const [page, setPage] = useState(0);
  const { upcoming, past, loading, error } = useMyAppointments();

  const list: Appointment[] = tab === "upcoming" ? upcoming : past;
  const totalPages = Math.ceil(list.length / PAGE_SIZE);
  const paged = list.slice(page * PAGE_SIZE, page * PAGE_SIZE + PAGE_SIZE);

  const initials = user?.nombre
    ? user.nombre.split(" ").map((n: string) => n[0]).join("").slice(0, 2).toUpperCase()
    : (user?.username?.[0]?.toUpperCase() ?? "?");

  const handleTabChange = (t: AppointmentsTab) => {
    setTab(t);
    setPage(0);
  };

  const handlePageChange = (p: number) => {
    setPage(p);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  return {
    user,
    tab,
    page,
    upcoming,
    list,
    paged,
    totalPages,
    loading,
    error,
    initials,
    handleTabChange,
    handlePageChange,
  };
}

export type UseMyAppointmentsPageReturn = ReturnType<typeof useMyAppointmentsPage>;
