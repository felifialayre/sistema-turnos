package ar.uba.fi.ingsoft1.product_example.employee.dto;

import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalTime;

public record EmployeeAvailabilityConfigDTO(
        Long id,
        Integer dayOfWeek,
        Boolean active,

        @JsonFormat(pattern = "HH:mm:ss")
        LocalTime startTime,

        @JsonFormat(pattern = "HH:mm:ss")
        LocalTime endTime,

        Boolean hasBreak,

        @JsonFormat(pattern = "HH:mm:ss")
        LocalTime breakStartTime,

        @JsonFormat(pattern = "HH:mm:ss")
        LocalTime breakEndTime
) {
    public EmployeeAvailabilityConfigDTO(EmployeeAvailabilityConfig config) {
        this(
                config.getId(),
                config.getDayOfWeek(),
                config.getActive(),
                config.getStartTime(),
                config.getEndTime(),
                config.getHasBreak() != null ? config.getHasBreak() : false,
                config.getBreakStartTime() != null ? config.getBreakStartTime() : LocalTime.of(13, 0),
                config.getBreakEndTime() != null ? config.getBreakEndTime() : LocalTime.of(14, 0)
        );
    }
}
