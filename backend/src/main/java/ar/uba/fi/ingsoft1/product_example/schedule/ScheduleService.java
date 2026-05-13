package ar.uba.fi.ingsoft1.product_example.schedule;

import ar.uba.fi.ingsoft1.product_example.catalog.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class ScheduleService {

    private final ScheduleConfigRepository scheduleRepository;
    private final UserRepository userRepository;
    private final CatalogServiceRepository catalogServiceRepository;

    public List<ScheduleConfigDTO> getSchedule(Long serviceId) {
        User user = getCurrentUser();
        CatalogService service = catalogServiceRepository.findById(serviceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (!service.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        List<ScheduleConfig> configs = scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(service);

        if (configs.isEmpty()) {
            List<ScheduleConfig> defaultSchedules = new java.util.ArrayList<>();
            for (int i = 1; i <= 7; i++) {
                boolean isWeekend = (i == 6 || i == 7);
                ScheduleConfig sc = new ScheduleConfig(null, service, i, !isWeekend,
                        LocalTime.of(9, 0), LocalTime.of(18, 0), service.getDurationMinutes(), 0,
                        false, LocalTime.of(13, 0), LocalTime.of(14, 0));
                defaultSchedules.add(scheduleRepository.save(sc));
            }
            return defaultSchedules.stream().map(ScheduleConfigDTO::new).toList();
        }
        return configs.stream().map(ScheduleConfigDTO::new).toList();
    }

    public List<ScheduleConfigDTO> updateSchedule(Long serviceId, List<ScheduleConfigDTO> updates) {
        User user = getCurrentUser();
        CatalogService service = catalogServiceRepository.findById(serviceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (!service.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        for (ScheduleConfigDTO update : updates) {
            if (update.active() != null && update.active()) {
                if (update.endTime().compareTo(update.startTime()) <= 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La hora de fin debe ser posterior a la de inicio.");
                }
                if (update.hasBreak() != null && update.hasBreak()) {
                    if (update.breakEndTime().compareTo(update.breakStartTime()) <= 0) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El fin del descanso debe ser posterior al inicio.");
                    }
                    if (update.breakStartTime().isBefore(update.startTime()) || update.breakEndTime().isAfter(update.endTime())) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El descanso debe estar dentro del horario de la jornada.");
                    }
                }
            }
        }

        List<ScheduleConfig> existingConfigs = scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(service);

        for (ScheduleConfigDTO update : updates) {
            existingConfigs.stream()
                    .filter(c -> c.getDayOfWeek().equals(update.dayOfWeek()))
                    .findFirst()
                    .ifPresent(c -> {
                        c.setActive(update.active());
                        c.setStartTime(update.startTime());
                        c.setEndTime(update.endTime());
                        c.setSlotDurationMinutes(update.slotDurationMinutes());
                        c.setPauseMinutes(update.pauseMinutes());
                        c.setHasBreak(update.hasBreak());
                        c.setBreakStartTime(update.breakStartTime());
                        c.setBreakEndTime(update.breakEndTime());
                        scheduleRepository.save(c);
                    });
        }
        return getSchedule(serviceId);
    }

    private User getCurrentUser() {
        JwtUserDetails userDetails = (JwtUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return userRepository.findByUsername(userDetails.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
