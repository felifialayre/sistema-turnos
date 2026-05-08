package ar.uba.fi.ingsoft1.product_example.employee;

import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;

import java.util.List;

record EmployeeAvailabilityImpactDTO(
        long affectedFutureAppointments,
        List<AppointmentDTO> appointmentsOutsideAvailability
) {
}
