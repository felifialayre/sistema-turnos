import { useCallback, useEffect, useRef, useState } from "react";

import { notificationsApi } from "@/services/notificationsApi";

const POLL_INTERVAL_MS = 15000;

export interface NotificationToast {
  id: string;
  title: string;
  body: string;
}

export function useNotificationsWatcher() {
  const [unread, setUnread] = useState(0);
  const [toasts, setToasts] = useState<NotificationToast[]>([]);
  const knownIds = useRef<Set<string>>(new Set());
  const initialized = useRef(false);

  const dismissToast = useCallback(
    (id: string) => setToasts((current) => current.filter((toast) => toast.id !== id)),
    [],
  );

  useEffect(() => {
    let active = true;

    const poll = async () => {
      try {
        const response = await notificationsApi.list();
        if (!active) return;

        const list = response.content;
        setUnread(list.filter((notification) => !notification.read).length);

        const fresh = list.filter((notification) => !knownIds.current.has(notification.id));
        list.forEach((notification) => knownIds.current.add(notification.id));

        if (initialized.current) {
          const freshUnread = fresh.filter((notification) => !notification.read);
          if (freshUnread.length > 0) {
            setToasts((current) => [
              ...current,
              ...freshUnread.map((notification) => ({
                id: notification.id,
                title: notification.title,
                body: notification.body,
              })),
            ]);
          }
        }
        initialized.current = true;
      } catch {
        if (!active) return;
      }
    };

    poll();
    const interval = setInterval(poll, POLL_INTERVAL_MS);

    return () => {
      active = false;
      clearInterval(interval);
    };
  }, []);

  return { unread, toasts, dismissToast };
}
