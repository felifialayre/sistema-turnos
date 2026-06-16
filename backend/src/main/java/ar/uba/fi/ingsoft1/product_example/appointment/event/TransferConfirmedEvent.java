package ar.uba.fi.ingsoft1.product_example.appointment.event;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import org.springframework.context.ApplicationEvent;

public class TransferConfirmedEvent extends ApplicationEvent {

    public TransferConfirmedEvent(Appointment appointment) {
        super(appointment);
    }

    public Appointment getAppointment() {
        return (Appointment) getSource();
    }
}
