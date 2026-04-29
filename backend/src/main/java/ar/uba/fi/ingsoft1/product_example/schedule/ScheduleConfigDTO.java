package ar.uba.fi.ingsoft1.product_example.schedule;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalTime;

public record ScheduleConfigDTO(
        Long id,
        Integer dayOfWeek,
        Boolean active,
        
        @JsonFormat(pattern = "HH:mm:ss")
        LocalTime startTime,
        
        @JsonFormat(pattern = "HH:mm:ss")
        LocalTime endTime,
        
        Integer slotDurationMinutes,
        Integer pauseMinutes
) {
    public ScheduleConfigDTO(ScheduleConfig config) {
        this(config.getId(), config.getDayOfWeek(), config.getActive(), 
             config.getStartTime(), config.getEndTime(), 
             config.getSlotDurationMinutes(), config.getPauseMinutes());
    }
}