package ar.uba.fi.ingsoft1.product_example.appointment.event;

import org.springframework.context.ApplicationEvent;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;

public class AppointmentCancelledByProviderEvent extends ApplicationEvent {

    public AppointmentCancelledByProviderEvent(Appointment appointment) {
        super(appointment);
    }

    public Appointment getAppointment() {
        return (Appointment) getSource();
    }
}
