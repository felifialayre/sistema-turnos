package ar.uba.fi.ingsoft1.product_example.appointment.availability;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.user.entity.User;

class LocalScheduleServiceTest {

    private LocalScheduleService service;
    private User provider;

    // 2026-06-01 = LUNES (dayOfWeek 1). 2026-06-06 = SÁBADO (dayOfWeek 6).
    private static final LocalDate LUNES = LocalDate.of(2026, 6, 1);
    private static final LocalDate SABADO = LocalDate.of(2026, 6, 6);

    @BeforeEach
    void setUp() {
        service = new LocalScheduleService();
        provider = new User();
        provider.setId(1L);
    }

    // ---------- computeLocalWindow ----------

    @Test
    void computeLocalWindow_localSinConfigurar_devuelveEmpty() {
        assertTrue(service.computeLocalWindow(provider, LUNES).isEmpty());
    }

    @Test
    void computeLocalWindow_diaNoEnDiasAtencion_devuelveEmpty() {
        provider.setDiasAtencion("1,2,3,4,5");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        assertTrue(service.computeLocalWindow(provider, SABADO).isEmpty());
    }

    @Test
    void computeLocalWindow_perDiaTienePrioridadSobreGeneral() {
        provider.setDiasAtencion("1");
        provider.setHorariosPorDia("{\"1\":\"08:00-12:00\"}");
        provider.setHorarioApertura("09:00");
        provider.setHorarioCierre("18:00");
        Optional<LocalScheduleService.TimeWindow> w = service.computeLocalWindow(provider, LUNES);
        assertTrue(w.isPresent());
        assertEquals(LocalTime.of(8, 0), w.get().open());
        assertEquals(LocalTime.of(12, 0), w.get().close());
    }

    @Test
    void computeLocalWindow_fallbackAlGeneralCuandoNoHayPerDia() {
        provider.setDiasAtencion("1");
        provider.setHorarioApertura("10:00");
        provider.setHorarioCierre("19:00");
        Optional<LocalScheduleService.TimeWindow> w = service.computeLocalWindow(provider, LUNES);
        assertTrue(w.isPresent());
        assertEquals(LocalTime.of(10, 0), w.get().open());
        assertEquals(LocalTime.of(19, 0), w.get().close());
    }

    @Test
    void computeLocalWindow_diaListadoSinHorasNiPerDiaNiGeneral_devuelveEmpty() {
        provider.setDiasAtencion("1");
        assertTrue(service.computeLocalWindow(provider, LUNES).isEmpty());
    }

    // ---------- validateSlotWithinLocalHours ----------

    @Test
    void validate_localSinConfigurar_lanza400ConMensajeEspecifico() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.validateSlotWithinLocalHours(provider, LUNES, LocalTime.of(10, 0), 60));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason() != null && ex.getReason().contains("no configuró"),
                "esperaba mensaje de sin-configurar, fue: " + ex.getReason());
    }

    @Test
    void validate_diaCerrado_lanza400ConMensajeFueraDeJornada() {
        provider.setDiasAtencion("1,2,3,4,5");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.validateSlotWithinLocalHours(provider, SABADO, LocalTime.of(10, 0), 60));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason() != null && ex.getReason().contains("fuera de la jornada"),
                "esperaba mensaje fuera-jornada, fue: " + ex.getReason());
    }

    @Test
    void validate_slotDentroDeVentana_noLanza() {
        provider.setDiasAtencion("1");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        assertDoesNotThrow(() -> service.validateSlotWithinLocalHours(provider, LUNES, LocalTime.of(10, 0), 60));
    }

    @Test
    void validate_slotTerminaJustoAlCierre_noLanza() {
        provider.setDiasAtencion("1");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        assertDoesNotThrow(() -> service.validateSlotWithinLocalHours(provider, LUNES, LocalTime.of(17, 0), 60));
    }

    @Test
    void validate_slotTerminaPasadoElCierre_lanza400() {
        provider.setDiasAtencion("1");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.validateSlotWithinLocalHours(provider, LUNES, LocalTime.of(17, 30), 60));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    // ---------- getOpenDays + hasAnyHoursConfigured ----------

    @Test
    void getOpenDays_localSinConfigurar_setVacio() {
        assertTrue(service.getOpenDays(provider).isEmpty());
        assertFalse(service.hasAnyHoursConfigured(provider));
    }

    @Test
    void getOpenDays_diasConPerDia_devuelveEsosDias() {
        provider.setDiasAtencion("1,2,3,4,5");
        provider.setHorariosPorDia(
                "{\"1\":\"09:00-18:00\",\"2\":\"09:00-18:00\",\"3\":\"09:00-18:00\","
              + "\"4\":\"09:00-18:00\",\"5\":\"09:00-18:00\"}");
        assertEquals(Set.of(1, 2, 3, 4, 5), service.getOpenDays(provider));
        assertTrue(service.hasAnyHoursConfigured(provider));
    }

    @Test
    void getOpenDays_diaListadoSinPerDiaNiGeneral_seExcluye() {
        provider.setDiasAtencion("1,2");
        provider.setHorariosPorDia("{\"1\":\"09:00-18:00\"}");
        // El 2 está listado pero no tiene per-día ni general -> excluido.
        assertEquals(Set.of(1), service.getOpenDays(provider));
        assertTrue(service.hasAnyHoursConfigured(provider));
    }

    @Test
    void getOpenDays_fallbackAlGeneral_incluyeTodosLosDiasListados() {
        provider.setDiasAtencion("1,2,3");
        provider.setHorarioApertura("09:00");
        provider.setHorarioCierre("18:00");
        assertEquals(Set.of(1, 2, 3), service.getOpenDays(provider));
    }
}
