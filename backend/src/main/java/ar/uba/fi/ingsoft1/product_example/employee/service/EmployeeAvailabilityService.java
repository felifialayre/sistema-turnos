package ar.uba.fi.ingsoft1.product_example.employee.service;

import ar.uba.fi.ingsoft1.product_example.employee.entity.Employee;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeAvailabilityConfigDTO;
import ar.uba.fi.ingsoft1.product_example.employee.entity.EmployeeAvailabilityConfig;
import ar.uba.fi.ingsoft1.product_example.employee.dto.EmployeeAvailabilityConfigDTO;
import ar.uba.fi.ingsoft1.product_example.employee.repository.EmployeeAvailabilityConfigRepository;
import ar.uba.fi.ingsoft1.product_example.employee.factory.EmployeeAvailabilityFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class EmployeeAvailabilityService {

    private final EmployeeAvailabilityConfigRepository availabilityRepository;
    private final EmployeeAvailabilityFactory availabilityFactory;

    public List<EmployeeAvailabilityConfig> getOrCreateConfigs(Employee employee) {
        List<EmployeeAvailabilityConfig> configs = availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee);
        if (configs.isEmpty()) {
            configs = availabilityFactory.createDefaultWeeklyAvailability(employee);
            configs = availabilityRepository.saveAll(configs);
        }
        return configs;
    }

    public List<EmployeeAvailabilityConfigDTO> getAvailabilityDTOs(Employee employee) {
        return getOrCreateConfigs(employee).stream()
                .map(EmployeeAvailabilityConfigDTO::new)
                .toList();
    }

    public List<EmployeeAvailabilityConfigDTO> updateAvailability(Employee employee, List<EmployeeAvailabilityConfigDTO> updates) {
        List<EmployeeAvailabilityConfig> configs = getOrCreateConfigs(employee);

        for (EmployeeAvailabilityConfigDTO update : updates) {
            validateAvailabilityUpdate(update);
            configs.stream()
                    .filter(config -> config.getDayOfWeek().equals(update.dayOfWeek()))
                    .findFirst()
                    .ifPresent(config -> {
                        config.setActive(update.active());
                        config.setStartTime(update.startTime());
                        config.setEndTime(update.endTime());
                        config.setHasBreak(update.hasBreak());
                        config.setBreakStartTime(update.breakStartTime());
                        config.setBreakEndTime(update.breakEndTime());
                        availabilityRepository.save(config);
                    });
        }

        return availabilityRepository.findByEmployeeOrderByDayOfWeekAsc(employee).stream()
                .map(EmployeeAvailabilityConfigDTO::new)
                .toList();
    }

    private void validateAvailabilityUpdate(EmployeeAvailabilityConfigDTO update) {
        if (update.dayOfWeek() == null || update.dayOfWeek() < 1 || update.dayOfWeek() > 7) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El día debe estar entre 1 y 7.");
        }
        if (Boolean.TRUE.equals(update.active())) {
            if (update.startTime() == null || update.endTime() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El horario activo debe tener inicio y fin.");
            }
            if (!update.endTime().isAfter(update.startTime())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La hora de fin debe ser posterior a la de inicio.");
            }
        }
    }
}