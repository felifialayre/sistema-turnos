package ar.uba.fi.ingsoft1.product_example.appointment.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.appointment.Appointment;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentDTO;
import ar.uba.fi.ingsoft1.product_example.appointment.AppointmentRepository;
import ar.uba.fi.ingsoft1.product_example.appointment.CancellationActor;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentMethod;
import ar.uba.fi.ingsoft1.product_example.appointment.PaymentStatus;
import ar.uba.fi.ingsoft1.product_example.appointment.event.TransferConfirmedEvent;
import ar.uba.fi.ingsoft1.product_example.appointment.event.TransferRejectedEvent;
import ar.uba.fi.ingsoft1.product_example.catalog.entity.CatalogService;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;

@Service
@Transactional
public class AppointmentPaymentService {

    private final AppointmentRepository appointmentRepository;
    private final CurrentUserResolver currentUserResolver;
    private final ApplicationEventPublisher eventPublisher;

    public AppointmentPaymentService(
            AppointmentRepository appointmentRepository,
            CurrentUserResolver currentUserResolver,
            ApplicationEventPublisher eventPublisher) {
        this.appointmentRepository = appointmentRepository;
        this.currentUserResolver = currentUserResolver;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public AppointmentDTO updatePayment(Long id, AppointmentPaymentUpdateDTO dto) {
        Appointment a = appointmentRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turno no encontrado: " + id));

        if (dto.paymentStatus() != null)  a.setPaymentStatus(dto.paymentStatus());
        if (dto.amountPaid() != null)     a.setAmountPaid(dto.amountPaid());
        if (dto.paymentMethod() != null)  a.setPaymentMethod(dto.paymentMethod());

        if (dto.paymentStatus() == PaymentStatus.FULL_PAID && dto.amountPaid() == null
                && a.getCatalogService() != null && a.getCatalogService().getPrice() != null) {
            a.setAmountPaid(a.getCatalogService().getPrice());
        }

        return AppointmentDTO.from(appointmentRepository.save(a));
    }

    public AppointmentDTO confirmTransfer(Long id) {
        User provider = currentUserResolver.getCurrentUser();
        Appointment a = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!a.getProvider().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (Boolean.TRUE.equals(a.getCancelled())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Turno cancelado.");
        }
        if (a.getPaymentMethod() != PaymentMethod.TRANSFER
                || a.getPaymentStatus() != PaymentStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El turno no está pendiente por transferencia.");
        }

        CatalogService service = a.getCatalogService();
        BigDecimal price = service != null && service.getPrice() != null
                ? service.getPrice() : BigDecimal.ZERO;
        a.setAmountPaid(price);
        a.setPaymentStatus(PaymentStatus.FULL_PAID);
        appointmentRepository.save(a);

        eventPublisher.publishEvent(new TransferConfirmedEvent(a));
        return AppointmentDTO.from(a);
    }

    public AppointmentDTO rejectTransfer(Long id, String reason) {
        User provider = currentUserResolver.getCurrentUser();
        Appointment a = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!a.getProvider().getId().equals(provider.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (Boolean.TRUE.equals(a.getCancelled())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Turno ya cancelado.");
        }
        if (a.getPaymentMethod() != PaymentMethod.TRANSFER
                || a.getPaymentStatus() != PaymentStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El turno no está pendiente por transferencia.");
        }
        String finalReason = (reason == null || reason.isBlank())
                ? "Transferencia no recibida" : reason;
        a.setCancelled(true);
        a.setCancelledAt(LocalDateTime.now());
        a.setCancelledBy(CancellationActor.PROVIDER);
        a.setCancellationReason(finalReason);
        appointmentRepository.save(a);

        eventPublisher.publishEvent(new TransferRejectedEvent(a, finalReason));
        return AppointmentDTO.from(a);
    }
}
