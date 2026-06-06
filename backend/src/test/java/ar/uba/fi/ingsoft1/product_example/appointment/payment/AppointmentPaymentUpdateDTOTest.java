package ar.uba.fi.ingsoft1.product_example.appointment.payment;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.Test;

class AppointmentPaymentUpdateDTOTest {

    @Test
    void recordExposesAllAccessors() {
        AppointmentPaymentUpdateDTO dto =
                new AppointmentPaymentUpdateDTO("FULL_PAID", new BigDecimal("5000.00"), "MERCADO_PAGO");

        assertEquals("FULL_PAID", dto.paymentStatus());
        assertEquals(new BigDecimal("5000.00"), dto.amountPaid());
        assertEquals("MERCADO_PAGO", dto.paymentMethod());
    }

    @Test
    void recordAllowsNullableFields() {
        AppointmentPaymentUpdateDTO dto = new AppointmentPaymentUpdateDTO(null, null, null);
        assertNull(dto.paymentStatus());
        assertNull(dto.amountPaid());
        assertNull(dto.paymentMethod());
    }

    @Test
    void recordEqualityRespectsAllComponents() {
        AppointmentPaymentUpdateDTO a =
                new AppointmentPaymentUpdateDTO("FULL_PAID", new BigDecimal("5000.00"), "CASH");
        AppointmentPaymentUpdateDTO b =
                new AppointmentPaymentUpdateDTO("FULL_PAID", new BigDecimal("5000.00"), "CASH");
        AppointmentPaymentUpdateDTO different =
                new AppointmentPaymentUpdateDTO("DEPOSIT_PAID", new BigDecimal("5000.00"), "CASH");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, different);
    }

    @Test
    void recordToStringIncludesAllFields() {
        AppointmentPaymentUpdateDTO dto =
                new AppointmentPaymentUpdateDTO("FULL_PAID", new BigDecimal("100"), "TRANSFER");
        String s = dto.toString();
        org.junit.jupiter.api.Assertions.assertTrue(s.contains("FULL_PAID"));
        org.junit.jupiter.api.Assertions.assertTrue(s.contains("TRANSFER"));
    }
}
