package ar.uba.fi.ingsoft1.product_example.schedule;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/schedules")
@RequiredArgsConstructor
@Tag(name = "Schedules")
public class ScheduleRestController {

    private final ScheduleService scheduleService;

    @GetMapping
    public List<ScheduleConfigDTO> getMySchedule() {
        return scheduleService.getMySchedule();
    }

    @PutMapping
    public List<ScheduleConfigDTO> updateMySchedule(@RequestBody List<ScheduleConfigDTO> updates) {
        return scheduleService.updateMySchedule(updates);
    }
}