package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeDeletePreviewDTO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import org.junit.jupiter.api.Test;

class EmployeeDeletePreviewDTOTest {

    @Test
    void exposesTurnosFuturos() {
        EmployeeDeletePreviewDTO dto = new EmployeeDeletePreviewDTO(5);
        assertEquals(5, dto.futureAppointments());
    }

    @Test
    void zeroIsValid() {
        EmployeeDeletePreviewDTO dto = new EmployeeDeletePreviewDTO(0);
        assertEquals(0, dto.futureAppointments());
    }

    @Test
    void equalityHashCodeAndToStringBehaveAsRecord() {
        EmployeeDeletePreviewDTO a = new EmployeeDeletePreviewDTO(3);
        EmployeeDeletePreviewDTO b = new EmployeeDeletePreviewDTO(3);
        EmployeeDeletePreviewDTO different = new EmployeeDeletePreviewDTO(7);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, different);
        org.junit.jupiter.api.Assertions.assertTrue(a.toString().contains("3"));
    }
}
