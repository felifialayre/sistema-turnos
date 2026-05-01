package ar.uba.fi.ingsoft1.product_example.schedule;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/catalog-services/{serviceId}/schedules")
@RequiredArgsConstructor
@Tag(name = "Schedules")
public class ScheduleRestController {

    private final ScheduleService scheduleService;

    @GetMapping
    public List<ScheduleConfigDTO> getSchedule(@PathVariable Long serviceId) {
        return scheduleService.getSchedule(serviceId);
    }

    @PutMapping
    public List<ScheduleConfigDTO> updateSchedule(@PathVariable Long serviceId, @RequestBody List<ScheduleConfigDTO> updates) {
        return scheduleService.updateSchedule(serviceId, updates);
    }
}