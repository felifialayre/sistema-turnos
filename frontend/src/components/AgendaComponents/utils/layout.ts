import { timeToMinutes } from "./date";

export const HOUR_HEIGHT = 64;

export const BLOCK_COLORS = [
  { bg: "#e0f7f4", border: "#14b8a6", text: "#0f766e" },
  { bg: "#fef9c3", border: "#eab308", text: "#854d0e" },
  { bg: "#fce7f3", border: "#ec4899", text: "#9d174d" },
  { bg: "#ede9fe", border: "#8b5cf6", text: "#5b21b6" },
  { bg: "#dbeafe", border: "#3b82f6", text: "#1e40af" },
];

export function getColor(id: number | null, colorMap: Map<number | null, number>) {
  const idx = colorMap.get(id) ?? 0;
  return BLOCK_COLORS[idx];
}

type TimeRangeItem = { id: number; startTime: string; endTime: string };

export function computeLayout<T extends TimeRangeItem>(
  items: T[],
): Map<number, { col: number; totalCols: number }> {
  const result = new Map<number, { col: number; totalCols: number }>();
  const sorted = [...items].sort((a, b) => timeToMinutes(a.startTime) - timeToMinutes(b.startTime));

  const clusters: T[][] = [];
  for (const item of sorted) {
    const start = timeToMinutes(item.startTime);
    const end = timeToMinutes(item.endTime);
    let placed = false;
    for (const cluster of clusters) {
      const overlapsAny = cluster.some((c) => {
        const cStart = timeToMinutes(c.startTime);
        const cEnd = timeToMinutes(c.endTime);
        return start < cEnd && end > cStart;
      });
      if (overlapsAny) {
        cluster.push(item);
        placed = true;
        break;
      }
    }
    if (!placed) clusters.push([item]);
  }

  for (const cluster of clusters) {
    const clusterSorted = [...cluster].sort(
      (a, b) => timeToMinutes(a.startTime) - timeToMinutes(b.startTime),
    );
    const colEnds: number[] = [];
    const cols: number[] = [];
    for (const item of clusterSorted) {
      const start = timeToMinutes(item.startTime);
      const end = timeToMinutes(item.endTime);
      let assigned = -1;
      for (let c = 0; c < colEnds.length; c++) {
        if (colEnds[c] <= start) {
          assigned = c;
          colEnds[c] = end;
          break;
        }
      }
      if (assigned === -1) {
        assigned = colEnds.length;
        colEnds.push(end);
      }
      cols.push(assigned);
    }
    const totalCols = colEnds.length;
    clusterSorted.forEach((item, i) => {
      result.set(item.id, { col: cols[i], totalCols });
    });
  }

  return result;
}
