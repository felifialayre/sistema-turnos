package ar.uba.fi.ingsoft1.product_example.employee.dto;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;

import java.util.List;

public record EmployeeAvailabilityImpactDTO(
        long affectedFutureAppointments,
        List<AppointmentDTO> appointmentsOutsideAvailability
) {
}
