package ar.uba.fi.ingsoft1.product_example.appointment.event;

import org.springframework.context.ApplicationEvent;

public class TransferReceiptUploadedEvent extends ApplicationEvent {

    public TransferReceiptUploadedEvent(Long appointmentId) {
        super(appointmentId);
    }

    public Long getAppointmentId() {
        return (Long) getSource();
    }
}
