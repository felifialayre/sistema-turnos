package ar.uba.fi.ingsoft1.product_example.schedule;

import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.catalog.repository.CatalogServiceRepository;
import ar.uba.fi.ingsoft1.product_example.schedule.security.ScheduleSecurityValidator;
import ar.uba.fi.ingsoft1.product_example.schedule.strategy.ScheduleGeneratorStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final ScheduleConfigRepository scheduleRepository;
    private final CatalogServiceRepository catalogServiceRepository;
    private final ScheduleGeneratorStrategy scheduleGeneratorStrategy;
    private final ScheduleSecurityValidator securityValidator;

    @Transactional
    public void createDefaultSchedule(CatalogService service) {
        List<ScheduleConfig> existing = scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(service);
        if (!existing.isEmpty()) return;
        
        List<ScheduleConfig> defaults = scheduleGeneratorStrategy.generateDefaults(service);
        scheduleRepository.saveAll(defaults);
    }

    @Transactional(readOnly = true)
    public List<ScheduleConfigDTO> getSchedule(Long serviceId) {
        CatalogService service = fetchServiceAndValidateOwnership(serviceId);
        List<ScheduleConfig> configs = scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(service);

        if (configs.isEmpty()) {
            List<ScheduleConfig> defaults = scheduleGeneratorStrategy.generateDefaults(service);
            configs = scheduleRepository.saveAll(defaults);
        }
        
        return configs.stream().map(ScheduleConfigDTO::new).toList();
    }

    @Transactional
    public List<ScheduleConfigDTO> updateSchedule(Long serviceId, List<ScheduleConfigDTO> updates) {
        CatalogService service = fetchServiceAndValidateOwnership(serviceId);
        validateUpdatePayload(updates);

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
                    });
        }
        
        scheduleRepository.saveAll(existingConfigs);
        return existingConfigs.stream().map(ScheduleConfigDTO::new).toList();
    }

    @Transactional
    public void deleteSchedulesByService(CatalogService service) {
        List<ScheduleConfig> configs = scheduleRepository.findByCatalogServiceOrderByDayOfWeekAsc(service);
        scheduleRepository.deleteAll(configs);
        scheduleRepository.flush();
    }

    private CatalogService fetchServiceAndValidateOwnership(Long serviceId) {
        CatalogService service = catalogServiceRepository.findById(serviceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Servicio no encontrado."));
        securityValidator.validateServiceOwnership(service);
        return service;
    }

    private void validateUpdatePayload(List<ScheduleConfigDTO> updates) {
        for (ScheduleConfigDTO update : updates) {
            if (Boolean.TRUE.equals(update.active())) {
                if (update.endTime().compareTo(update.startTime()) <= 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La hora de fin debe ser posterior a la de inicio.");
                }
            }
        }
    }
}