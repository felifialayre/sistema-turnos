package ar.uba.fi.ingsoft1.product_example.appointment.blocking;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class BlockTest {

    @Test
    void overlaps_fullDayMatchesAnySlot_partialOnlyWhenRangesIntersect() {
        LocalDate date = LocalDate.now().plusDays(1);

        // Un bloqueo de día completo (sin horario) tapa cualquier slot.
        Block fullDay = new Block(null, null, date, null, null, "feriado");
        assertTrue(fullDay.isFullDay());
        assertTrue(fullDay.overlaps(LocalTime.of(8, 0), LocalTime.of(8, 30)));

        // Un bloqueo parcial 10:00-11:00 solo se solapa con slots que intersectan el rango.
        Block partial = new Block(null, null, date, LocalTime.of(10, 0), LocalTime.of(11, 0), "almuerzo");
        assertFalse(partial.isFullDay());
        assertTrue(partial.overlaps(LocalTime.of(10, 30), LocalTime.of(11, 30)));   // intersecta
        assertFalse(partial.overlaps(LocalTime.of(11, 0), LocalTime.of(11, 30)));   // arranca justo al cerrar
        assertFalse(partial.overlaps(LocalTime.of(9, 0), LocalTime.of(10, 0)));     // termina justo al abrir
    }
}
