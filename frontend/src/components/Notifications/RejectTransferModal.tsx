import { useRejectTransferModal } from "./hooks/useRejectTransferModal";
import RejectTransferModalView from "./RejectTransferModalView";

interface RejectTransferModalProps {
  open: boolean;
  loading?: boolean;
  appointmentLabel?: string | null;
  onClose: () => void;
  onConfirm: (reason: string) => void | Promise<void>;
}

export default function RejectTransferModal(props: RejectTransferModalProps) {
  return <RejectTransferModalView {...useRejectTransferModal(props)} />;
}
