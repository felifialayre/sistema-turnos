package ar.uba.fi.ingsoft1.product_example.appointment.event;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import org.springframework.context.ApplicationEvent;

public class TransferRejectedEvent extends ApplicationEvent {

    private final String reason;

    public TransferRejectedEvent(Appointment appointment, String reason) {
        super(appointment);
        this.reason = reason;
    }

    public Appointment getAppointment() {
        return (Appointment) getSource();
    }

    public String getReason() {
        return reason;
    }
}
