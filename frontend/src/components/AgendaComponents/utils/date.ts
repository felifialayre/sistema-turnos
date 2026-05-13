export const TODAY = (() => {
  const d = new Date();
  d.setHours(0, 0, 0, 0);
  return d;
})();

export function toDateString(d: Date): string {
  return d.toISOString().slice(0, 10);
}

export function getWeekStart(d: Date): Date {
  const day = d.getDay();
  const diff = day === 0 ? -6 : 1 - day;
  const monday = new Date(d);
  monday.setDate(d.getDate() + diff);
  monday.setHours(0, 0, 0, 0);
  return monday;
}

export function addDays(d: Date, n: number): Date {
  const r = new Date(d);
  r.setDate(r.getDate() + n);
  return r;
}

export function formatDayHeader(d: Date): { dow: string; num: number } {
  const dows = ["Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb"];
  return { dow: dows[d.getDay()], num: d.getDate() };
}

export function formatMonth(d: Date): string {
  const months = ["Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"];
  return `${months[d.getMonth()]} ${d.getFullYear()}`;
}

export function timeToMinutes(t: string): number {
  const [h, m] = t.split(":").map(Number);
  return h * 60 + m;
}

export function isToday(d: Date): boolean {
  return toDateString(d) === toDateString(TODAY);
}
