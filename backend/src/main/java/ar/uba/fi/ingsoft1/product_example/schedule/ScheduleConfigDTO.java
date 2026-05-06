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
        Integer pauseMinutes,

        Boolean hasBreak,

        @JsonFormat(pattern = "HH:mm:ss")
        LocalTime breakStartTime,

        @JsonFormat(pattern = "HH:mm:ss")
        LocalTime breakEndTime
) {
    public ScheduleConfigDTO(Long id, Integer dayOfWeek, Boolean active, 
                             LocalTime startTime, LocalTime endTime, 
                             Integer slotDurationMinutes, Integer pauseMinutes) {
        this(id, dayOfWeek, active, startTime, endTime, slotDurationMinutes, pauseMinutes, 
             false, LocalTime.of(13, 0), LocalTime.of(14, 0));
        }

    public ScheduleConfigDTO(ScheduleConfig config) {
        this(config.getId(), config.getDayOfWeek(), config.getActive(),
            config.getStartTime(), config.getEndTime(),
            config.getSlotDurationMinutes(), config.getPauseMinutes(),
            config.getHasBreak() != null ? config.getHasBreak() : false,
            config.getBreakStartTime() != null ? config.getBreakStartTime() : LocalTime.of(13, 0),
            config.getBreakEndTime() != null ? config.getBreakEndTime() : LocalTime.of(14, 0));
    }
}