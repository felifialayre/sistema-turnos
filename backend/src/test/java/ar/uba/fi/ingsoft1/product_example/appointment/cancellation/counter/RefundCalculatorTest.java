package ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter;
import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;

class RefundCalculatorTest {

    private RefundCalculator calc;
    private CatalogService service;
    private Appointment appt;

    // Turno: martes 2026-06-02 a las 15:00. Precio $10000. Seña 30% = $3000.
    private static final LocalDate TURNO_FECHA = LocalDate.of(2026, 6, 2);
    private static final LocalTime TURNO_HORA = LocalTime.of(15, 0);
    private static final BigDecimal PRECIO = new BigDecimal("10000.00");
    private static final BigDecimal SENA_PCT = new BigDecimal("30");
    private static final BigDecimal SENA = new BigDecimal("3000.00");

    @BeforeEach
    void setUp() {
        calc = new RefundCalculator();

        service = new CatalogService();
        service.setPrice(PRECIO);
        service.setDepositRequired(true);
        service.setDepositPercentage(SENA_PCT);
        service.setDepositRefundable(true);
        // sin cancellationWindowHours seteado → usa default 24h

        appt = new Appointment();
        appt.setDate(TURNO_FECHA);
        appt.setStartTime(TURNO_HORA);
        appt.setCatalogService(service);
    }

    private LocalDateTime hoursBeforeTurno(int hours) {
        return LocalDateTime.of(TURNO_FECHA, TURNO_HORA).minusHours(hours);
    }

    // ---------- paymentStatus NONE ----------

    @Test
    void noneAlways_devuelveCero() {
        appt.setPaymentStatus(PaymentStatus.NONE);
        appt.setAmountPaid(BigDecimal.ZERO);
        assertEquals(0, calc.calculate(appt, hoursBeforeTurno(48)).compareTo(BigDecimal.ZERO));
        assertEquals(0, calc.calculate(appt, hoursBeforeTurno(1)).compareTo(BigDecimal.ZERO));
    }

    @Test
    void paymentStatusNullTratadoComoNone() {
        appt.setPaymentStatus(null);
        appt.setAmountPaid(BigDecimal.ZERO);
        assertEquals(0, calc.calculate(appt, hoursBeforeTurno(48)).compareTo(BigDecimal.ZERO));
    }

    // ---------- paymentStatus DEPOSIT_PAID ----------

    @Test
    void depositPaid_dentroDeVentana_yRefundable_devuelveSena() {
        appt.setPaymentStatus(PaymentStatus.DEPOSIT_PAID);
        appt.setAmountPaid(SENA);
        // 48h antes (ventana default 24h) → dentro
        assertEquals(0, calc.calculate(appt, hoursBeforeTurno(48)).compareTo(SENA));
    }

    @Test
    void depositPaid_fueraDeVentana_devuelveCero() {
        appt.setPaymentStatus(PaymentStatus.DEPOSIT_PAID);
        appt.setAmountPaid(SENA);
        // 12h antes (ventana default 24h) → fuera
        assertEquals(0, calc.calculate(appt, hoursBeforeTurno(12)).compareTo(BigDecimal.ZERO));
    }

    @Test
    void depositPaid_noRefundable_devuelveCeroAunDentroDeVentana() {
        service.setDepositRefundable(false);
        appt.setPaymentStatus(PaymentStatus.DEPOSIT_PAID);
        appt.setAmountPaid(SENA);
        assertEquals(0, calc.calculate(appt, hoursBeforeTurno(48)).compareTo(BigDecimal.ZERO));
    }

    // ---------- paymentStatus FULL_PAID ----------

    @Test
    void fullPaid_dentroDeVentana_devuelveTodo() {
        appt.setPaymentStatus(PaymentStatus.FULL_PAID);
        appt.setAmountPaid(PRECIO);
        assertEquals(0, calc.calculate(appt, hoursBeforeTurno(48)).compareTo(PRECIO));
    }

    @Test
    void fullPaid_fueraDeVentana_devuelveTotalMenosSena() {
        appt.setPaymentStatus(PaymentStatus.FULL_PAID);
        appt.setAmountPaid(PRECIO);
        // 12h antes → fuera. Devuelve $10000 - $3000 = $7000.
        BigDecimal expected = PRECIO.subtract(SENA);
        assertEquals(0, calc.calculate(appt, hoursBeforeTurno(12)).compareTo(expected));
    }

    @Test
    void fullPaid_fueraDeVentana_sinSena_devuelveTodoIgual() {
        // Si el servicio no tiene seña configurada, fuera de ventana no hay nada que descontar.
        service.setDepositRequired(false);
        service.setDepositPercentage(null);
        appt.setPaymentStatus(PaymentStatus.FULL_PAID);
        appt.setAmountPaid(PRECIO);
        assertEquals(0, calc.calculate(appt, hoursBeforeTurno(12)).compareTo(PRECIO));
    }

    // ---------- ventana configurable por servicio ----------

    @Test
    void servicioConVentanaMasGenerosa_respeta48h() {
        service.setCancellationWindowHours(48);
        appt.setPaymentStatus(PaymentStatus.FULL_PAID);
        appt.setAmountPaid(PRECIO);
        // 36h antes: con default 24h estaría DENTRO, pero la ventana es 48h → ahora está FUERA.
        BigDecimal expected = PRECIO.subtract(SENA);
        assertEquals(0, calc.calculate(appt, hoursBeforeTurno(36)).compareTo(expected));
    }

    @Test
    void servicioConVentanaMasCorta_respeta6h() {
        service.setCancellationWindowHours(6);
        appt.setPaymentStatus(PaymentStatus.FULL_PAID);
        appt.setAmountPaid(PRECIO);
        // 12h antes: con default 24h estaría FUERA, pero la ventana es 6h → ahora está DENTRO.
        assertEquals(0, calc.calculate(appt, hoursBeforeTurno(12)).compareTo(PRECIO));
    }

    // ---------- borde exacto ----------

    @Test
    void exactoEnElDeadline_seConsideraFueraDeVentana() {
        // ahora == deadline → withinWindow es estrictamente "antes", entonces false.
        appt.setPaymentStatus(PaymentStatus.FULL_PAID);
        appt.setAmountPaid(PRECIO);
        assertFalse(calc.withinWindow(appt, hoursBeforeTurno(24)));
        BigDecimal expected = PRECIO.subtract(SENA);
        assertEquals(0, calc.calculate(appt, hoursBeforeTurno(24)).compareTo(expected));
    }

    @Test
    void unSegundoAntesDelDeadline_estaDentro() {
        appt.setPaymentStatus(PaymentStatus.FULL_PAID);
        appt.setAmountPaid(PRECIO);
        LocalDateTime apenasAntes = LocalDateTime.of(TURNO_FECHA, TURNO_HORA).minusHours(24).minusSeconds(1);
        assertTrue(calc.withinWindow(appt, apenasAntes));
    }
}
