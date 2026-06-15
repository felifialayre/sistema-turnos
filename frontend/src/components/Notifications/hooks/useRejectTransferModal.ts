import { type FormEvent, useEffect, useRef, useState } from "react";

export const MAX_REASON = 240;

interface RejectTransferModalProps {
  open: boolean;
  loading?: boolean;
  appointmentLabel?: string | null;
  onClose: () => void;
  onConfirm: (reason: string) => void | Promise<void>;
}

export function useRejectTransferModal(props: RejectTransferModalProps) {
  const { open, loading = false, onClose, onConfirm } = props;
  const [reason, setReason] = useState("");
  const textareaRef = useRef<HTMLTextAreaElement | null>(null);

  useEffect(() => {
    if (open) {
      setReason("");
      const t = setTimeout(() => textareaRef.current?.focus(), 60);
      return () => clearTimeout(t);
    }
  }, [open]);

  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape" && !loading) onClose();
    };
    window.addEventListener("keydown", onKey);
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      window.removeEventListener("keydown", onKey);
      document.body.style.overflow = prevOverflow;
    };
  }, [open, loading, onClose]);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (loading) return;
    await onConfirm(reason.trim());
  };

  return { ...props, loading, reason, setReason, textareaRef, handleSubmit };
}

export type UseRejectTransferModalReturn = ReturnType<typeof useRejectTransferModal>;
