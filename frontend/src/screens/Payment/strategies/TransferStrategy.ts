import type { PaymentStrategy, StrategyActions, StrategyContext } from "./types";

export class TransferStrategy implements PaymentStrategy {
  readonly id = "transfer";

  async process(ctx: StrategyContext, actions: StrategyActions): Promise<void> {
    const { provider, draft, amountToPay, transferReceipt } = ctx;

    if (!provider?.slug || !draft.serviceId || !draft.date || !draft.time || !draft.clientName) {
      actions.showError("Datos incompletos", "Faltan datos obligatorios para confirmar la reserva.");
      return;
    }

    actions.setSubmitting(true);
    try {
      const appointment = await actions.createAppointment(provider.slug, {
        catalogServiceId: draft.serviceId,
        employeeId: draft.employeeId ?? null,
        date: draft.date,
        startTime: draft.time,
        clientName: draft.clientName,
        clientLastName: draft.clientLastName,
        clientEmail: draft.clientEmail,
        clientPhone: draft.clientPhone,
        telegramChatId: draft.telegramChatId,
        holdToken: draft.holdToken,
        paymentStatus: "PENDING",
        amountPaid: amountToPay,
        paymentMethod: "TRANSFER",
      });

      if (transferReceipt && appointment?.id) {
        try {
          await actions.uploadReceipt(appointment.id, transferReceipt);
        } catch (e) {
          console.error("Error uploading transfer receipt", e);
        }
      }

      actions.saveAndNavigate({
        id: `TRF-${Math.random().toString(36).substring(2, 11).toUpperCase()}`,
        status: "APPROVED",
        message: "Reserva registrada. Queda PENDIENTE hasta que el prestador confirme la transferencia.",
        method: "TRANSFER",
      });
    } catch {
      actions.showError("Error", "Hubo un error al registrar tu transferencia.");
    } finally {
      actions.setSubmitting(false);
    }
  }

  getButtonLabel(_amount: number, isSubmitting: boolean): string {
    return isSubmitting ? "Procesando reserva..." : "Confirmar pago por transferencia →";
  }
}
