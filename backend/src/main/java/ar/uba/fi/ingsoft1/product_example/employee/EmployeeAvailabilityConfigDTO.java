package ar.uba.fi.ingsoft1.product_example.employee;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalTime;

record EmployeeAvailabilityConfigDTO(
        Long id,
        Integer dayOfWeek,
        Boolean active,

        @JsonFormat(pattern = "HH:mm:ss")
        LocalTime startTime,

        @JsonFormat(pattern = "HH:mm:ss")
        LocalTime endTime,

        Integer pauseMinutes
) {
    public EmployeeAvailabilityConfigDTO(EmployeeAvailabilityConfig config) {
        this(
                config.getId(),
                config.getDayOfWeek(),
                config.getActive(),
                config.getStartTime(),
                config.getEndTime(),
                config.getPauseMinutes()
        );
    }
}
