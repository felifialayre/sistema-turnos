import { useEffect, useRef, useState } from "react";

function secondsLeft(expiresAt?: string): number {
  if (!expiresAt) return 0;
  return Math.max(0, Math.floor((new Date(expiresAt).getTime() - Date.now()) / 1000));
}

export function useSlotHoldCountdown(expiresAt: string | undefined, onExpire: () => void) {
  const [remaining, setRemaining] = useState(() => secondsLeft(expiresAt));
  const onExpireRef = useRef(onExpire);
  onExpireRef.current = onExpire;

  useEffect(() => {
    if (!expiresAt) return;
    const tick = () => {
      const left = secondsLeft(expiresAt);
      setRemaining(left);
      return left;
    };
    if (tick() <= 0) {
      onExpireRef.current();
      return;
    }
    const id = setInterval(() => {
      if (tick() <= 0) {
        clearInterval(id);
        onExpireRef.current();
      }
    }, 1000);
    return () => clearInterval(id);
  }, [expiresAt]);

  return remaining;
}

export function formatCountdown(totalSeconds: number): string {
  const mm = String(Math.floor(totalSeconds / 60)).padStart(2, "0");
  const ss = String(totalSeconds % 60).padStart(2, "0");
  return `${mm}:${ss}`;
}
