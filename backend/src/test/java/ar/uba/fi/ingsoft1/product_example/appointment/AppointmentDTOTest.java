package ar.uba.fi.ingsoft1.product_example.appointment;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class AppointmentDTOTest {

    private static final User PROVIDER = new User("admin@test.com", "pass", UserRole.ADMIN, "Juan", null, "Peluquería");

    private Appointment buildAppointment(CatalogService service) {
        return new Appointment(
            service, PROVIDER, null,
            LocalDate.of(2025, 6, 1),
            LocalTime.of(10, 0),
            LocalTime.of(10, 30),
            "Cliente de prueba", null, "test@mail.com", null, null, true
        );
    }

    @Test
    void fromAppointmentWithDeposit_includesDepositAmount() {
        var service = new CatalogService("Corte", 30, new BigDecimal("1000.00"), PROVIDER);
        service.setDepositRequired(true);
        service.setDepositPercentage(new BigDecimal("30.00"));
        service.setDepositRefundable(false);

        var dto = AppointmentDTO.from(buildAppointment(service));

        assertTrue(dto.depositRequired());
        assertEquals("300.00", dto.depositAmount());
        assertFalse(dto.depositRefundable());
    }

    @Test
    void fromAppointmentWithoutDeposit_depositAmountIsNull() {
        var service = new CatalogService("Corte", 30, new BigDecimal("1000.00"), PROVIDER);

        var dto = AppointmentDTO.from(buildAppointment(service));

        assertFalse(dto.depositRequired());
        assertNull(dto.depositAmount());
        assertNull(dto.depositRefundable());
    }

    @Test
    void fromAppointmentWithDeposit_refundableTrue() {
        var service = new CatalogService("Masaje", 60, new BigDecimal("2000.00"), PROVIDER);
        service.setDepositRequired(true);
        service.setDepositPercentage(new BigDecimal("50.00"));
        service.setDepositRefundable(true);

        var dto = AppointmentDTO.from(buildAppointment(service));

        assertEquals("1000.00", dto.depositAmount());
        assertTrue(dto.depositRefundable());
    }
}
