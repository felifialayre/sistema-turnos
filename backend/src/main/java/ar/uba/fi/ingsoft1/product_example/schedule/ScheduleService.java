package ar.uba.fi.ingsoft1.product_example.schedule;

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
import java.util.ArrayList;

@Service
@Transactional
@RequiredArgsConstructor
public class ScheduleService {

    private final ScheduleConfigRepository scheduleRepository;
    private final UserRepository userRepository;

    // Obtiene la configuración de horarios del usuario logueado.
        // Si el usuario todavía no tiene horarios configurados, crea automáticamente los 7 días con valores por defecto.
    public List<ScheduleConfigDTO> getMySchedule() {
        User user = getCurrentUser();
        List<ScheduleConfig> configs = scheduleRepository.findByUserOrderByDayOfWeekAsc(user);
        
        if (configs.isEmpty()) {
            List<ScheduleConfig> newConfigs = new ArrayList<>();
            for (int i = 1; i <= 7; i++) {
                boolean isWeekend = (i == 6 || i == 7);
                ScheduleConfig sc = new ScheduleConfig(null, user, i, !isWeekend, 
                        LocalTime.of(9, 0), LocalTime.of(18, 0), 30, 0);
                configs.add(scheduleRepository.save(sc));
            }
            configs = newConfigs; // Reasignamos para devolverla
        }
        return configs.stream().map(ScheduleConfigDTO::new).toList();
    }

    // Actualiza los horarios del usuario logueado usando la lista enviada desde el cliente.
    public List<ScheduleConfigDTO> updateMySchedule(List<ScheduleConfigDTO> updates) {
        User user = getCurrentUser();
        List<ScheduleConfig> existingConfigs = scheduleRepository.findByUserOrderByDayOfWeekAsc(user);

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
        return getMySchedule();
    }

    // Obtiene el usuario actualmente autenticado leyendo la información guardada en el JWT.
    private User getCurrentUser() {
        JwtUserDetails userDetails = (JwtUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return userRepository.findByUsername(userDetails.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}