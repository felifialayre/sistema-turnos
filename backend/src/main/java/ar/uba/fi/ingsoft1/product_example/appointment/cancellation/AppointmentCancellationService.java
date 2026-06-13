package ar.uba.fi.ingsoft1.product_example.appointment.cancellation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.CancellationActor;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.ClientCancellationCounterService;
import ar.uba.fi.ingsoft1.product_example.appointment.cancellation.counter.RefundCalculator;
import ar.uba.fi.ingsoft1.product_example.appointment.event.AppointmentCancelledByProviderEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.event.CatalogServiceDeletedEvent;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

@Service
@Transactional
public class AppointmentCancellationService {

    private final AppointmentRepository appointmentRepository;
    private final ClientCancellationCounterService cancellationCounterService;
    private final RefundCalculator refundCalculator;
    private final ApplicationEventPublisher eventPublisher;
    private final CurrentUserResolver currentUserResolver;

    public AppointmentCancellationService(
            AppointmentRepository appointmentRepository,
            ClientCancellationCounterService cancellationCounterService,
            RefundCalculator refundCalculator,
            ApplicationEventPublisher eventPublisher,
            CurrentUserResolver currentUserResolver) {
        this.appointmentRepository = appointmentRepository;
        this.cancellationCounterService = cancellationCounterService;
        this.refundCalculator = refundCalculator;
        this.eventPublisher = eventPublisher;
        this.currentUserResolver = currentUserResolver;
    }

    public boolean cancelAppointment(Long appointmentId, boolean notifyClient) {
        User provider = currentUserResolver.getCurrentUser();

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turno no encontrado."));

        if (!appointment.getProvider().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo podés cancelar tus propios turnos.");
        }
        if (Boolean.TRUE.equals(appointment.getCancelled())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El turno ya está cancelado.");
        }

        ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate today = ZonedDateTime.now(zone).toLocalDate();
        LocalTime now = ZonedDateTime.now(zone).toLocalTime();
        boolean isPast = appointment.getDate().isBefore(today)
                || (appointment.getDate().isEqual(today) && appointment.getStartTime().isBefore(now));

        if (isPast) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede cancelar un turno pasado.");
        }

        LocalDateTime cancelMoment = LocalDateTime.now();
        appointment.setCancelled(true);
        appointment.setCancellationReason("cancelación del prestador");
        appointment.setCancelledAt(cancelMoment);
        appointment.setCancelledBy(CancellationActor.PROVIDER);
        appointment.setRefundAmount(refundCalculator.calculate(appointment, cancelMoment));
        appointmentRepository.save(appointment);
        cancellationCounterService.increment(appointment.getProvider(), appointment.getClientEmail(), CancellationActor.PROVIDER);
        boolean hasTelegram = appointment.getClientTelegramChatId() != null;

        if (notifyClient) {
            eventPublisher.publishEvent(new AppointmentCancelledByProviderEvent(appointment));
        }

        return notifyClient && hasTelegram;
    }

    @EventListener
    public void handleCatalogServiceDeleted(CatalogServiceDeletedEvent event) {
        List<Appointment> cancelledAppointments = appointmentRepository.findByCatalogServiceAndCancelledTrue(event.getCatalogService());
        cancelledAppointments.forEach(appointment -> appointment.setCatalogService(null));
        appointmentRepository.saveAll(cancelledAppointments);
    }
}
