package ar.uba.fi.ingsoft1.product_example.appointment.event;

import java.math.BigDecimal;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import org.springframework.context.ApplicationEvent;

public class TransferPendingEvent extends ApplicationEvent {

    private final BigDecimal declaredAmount;

    public TransferPendingEvent(Appointment appointment, BigDecimal declaredAmount) {
        super(appointment);
        this.declaredAmount = declaredAmount;
    }

    public Appointment getAppointment() {
        return (Appointment) getSource();
    }

    public BigDecimal getDeclaredAmount() {
        return declaredAmount;
    }
}
