package ar.uba.fi.ingsoft1.product_example.appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.context.event.EventListener;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceDeletedEvent;
import ar.uba.fi.ingsoft1.product_example.telegram.notification.TelegramNotificationService;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

@Service
@Transactional
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final ClientCancellationCounterService cancellationCounterService;
    private final RefundCalculator refundCalculator;
    private final TelegramNotificationService telegramNotificationService;
    private final CurrentUserResolver currentUserResolver;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            ClientCancellationCounterService cancellationCounterService,
            RefundCalculator refundCalculator,
            TelegramNotificationService telegramNotificationService,
            CurrentUserResolver currentUserResolver) {
        this.appointmentRepository = appointmentRepository;
        this.cancellationCounterService = cancellationCounterService;
        this.refundCalculator = refundCalculator;
        this.telegramNotificationService = telegramNotificationService;
        this.currentUserResolver = currentUserResolver;
    }

    public List<AppointmentDTO> getAppointmentsByDate(LocalDate date) {
        User provider = currentUserResolver.getCurrentUser();
        return appointmentRepository.findByProviderAndDate(provider, date)
                .stream().map(AppointmentDTO::from).toList();
    }

    public List<AppointmentDTO> getAppointmentsByRange(LocalDate from, LocalDate to) {
        User provider = currentUserResolver.getCurrentUser();
        return appointmentRepository.findByProviderAndDateBetween(provider, from, to)
                .stream().map(AppointmentDTO::from).toList();
    }

    public Appointment getById(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Appointment not found with id: " + id
                ));
    }

    public boolean cancelAppointment(Long appointmentId, boolean notifyClient) {
        User provider = currentUserResolver.getCurrentUser();

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found."));

        if (!appointment.getProvider().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only cancel your own appointments.");
        }
        if (Boolean.TRUE.equals(appointment.getCancelled())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment is already cancelled.");
        }

        ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate today = ZonedDateTime.now(zone).toLocalDate();
        LocalTime now = ZonedDateTime.now(zone).toLocalTime();
        boolean isPast = appointment.getDate().isBefore(today)
                || (appointment.getDate().isEqual(today) && appointment.getStartTime().isBefore(now));

        if (isPast) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot cancel a past appointment.");
        }

        LocalDateTime cancelMoment = LocalDateTime.now();
        appointment.setCancelled(true);
        appointment.setCancellationReason("cancelación del prestador");
        appointment.setCancelledAt(cancelMoment);
        appointment.setCancelledBy("PROVIDER");
        appointment.setRefundAmount(refundCalculator.calculate(appointment, cancelMoment));
        appointmentRepository.save(appointment);
        cancellationCounterService.increment(appointment.getProvider(), appointment.getClientEmail(), "PROVIDER");
        boolean notified = false;

        if (notifyClient && appointment.getClientTelegramChatId() != null) {
            try {
                String bookingUrl = provider.getPublicBookingUrl();
                notified = telegramNotificationService.sendCancellationNotice(appointment.getClientTelegramChatId(), appointment, bookingUrl);
            } catch (Exception e) {
                System.err.println("Error al enviar notificación de cancelación: " + e.getMessage());
            }
        }

        return notified;
    }

    @EventListener
    public void handleCatalogServiceDeleted(CatalogServiceDeletedEvent event) {
        List<Appointment> cancelledAppointments = appointmentRepository.findByCatalogServiceAndCancelledTrue(event.getCatalogService());
        cancelledAppointments.forEach(appointment -> appointment.setCatalogService(null));
        appointmentRepository.saveAll(cancelledAppointments);
    }
}
