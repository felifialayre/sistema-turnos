package ar.uba.fi.ingsoft1.product_example.schedule;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import org.springframework.context.event.EventListener;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceCreatedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceDeletedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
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

    public void createDefaultSchedule(CatalogService service) {
        List<ScheduleConfig> existing = scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(service);
        if (!existing.isEmpty()) return;
        for (int i = 1; i <= 7; i++) {
            boolean isWeekend = (i == 6 || i == 7);
            ScheduleConfig sc = new ScheduleConfig(null, service, i, !isWeekend,
                    LocalTime.of(9, 0), LocalTime.of(18, 0), service.getDurationMinutes(), 0);
            scheduleRepository.save(sc);
        }
    }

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
                        LocalTime.of(9, 0), LocalTime.of(18, 0), service.getDurationMinutes(), 0);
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

    @EventListener
    public void handleCatalogServiceCreated(CatalogServiceCreatedEvent event) {
        createDefaultSchedule(event.getCatalogService());
    }

    @EventListener
    public void handleCatalogServiceDeleted(CatalogServiceDeletedEvent event) {
        scheduleRepository.deleteAll(scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(event.getCatalogService()));
        scheduleRepository.flush();
    }
}