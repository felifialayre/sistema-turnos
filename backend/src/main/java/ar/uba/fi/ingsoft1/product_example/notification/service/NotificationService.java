package ar.uba.fi.ingsoft1.product_example.notification.service;

import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ar.uba.fi.ingsoft1.product_example.notification.dto.AppointmentNotificationContext;
import ar.uba.fi.ingsoft1.product_example.notification.dto.NotificationDTO;
import ar.uba.fi.ingsoft1.product_example.notification.dto.NotificationSearchDTO;
import ar.uba.fi.ingsoft1.product_example.notification.entity.Notification;
import ar.uba.fi.ingsoft1.product_example.notification.repository.NotificationRepository;
import ar.uba.fi.ingsoft1.product_example.shared.CurrentUserResolver;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final String TYPE_TURNO           = "turno";
    private static final String TYPE_TRANSFER_PENDING = "transfer_pending";

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final NotificationRepository notificationRepository;
    private final UserRepository         userRepository;
    private final NotificationFactory    notificationFactory;
    private final CurrentUserResolver    currentUserResolver;

    @Transactional(readOnly = true)
    public PageResponse<NotificationDTO> listForCurrentUser(NotificationSearchDTO filter) {
        User user = currentUserResolver.getCurrentUser();
        List<NotificationDTO> allItems = notificationRepository
                .findByProviderOrderByCreatedAtDesc(user)
                .stream()
                .map(NotificationDTO::from)
                .toList();

        int startIdx = filter.page() * filter.size();
        int endIdx   = Math.min(startIdx + filter.size(), allItems.size());
        return PageResponse.of(allItems.subList(startIdx, endIdx), filter.page(), filter.size(), allItems.size());
    }

    @Transactional
    public void markAllRead() {
        User user = currentUserResolver.getCurrentUser();
        List<Notification> unread = notificationRepository.findByProviderAndReadFalse(user);
        unread.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unread);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyAppointmentCancelledByClient(AppointmentNotificationContext ctx) {
        userRepository.findById(ctx.providerId()).ifPresent(provider -> {
            String body = String.format(
                    "%s canceló su turno de %s del %s a las %s.",
                    buildFullName(ctx.clientName(), ctx.clientLastName()),
                    resolveServiceName(ctx.serviceName()),
                    ctx.date().format(DATE_FORMAT),
                    ctx.startTime().format(TIME_FORMAT)
            );
            notificationRepository.save(
                    notificationFactory.create(provider, "Turno cancelado por el cliente", body, TYPE_TURNO)
            );
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyTransferPending(AppointmentNotificationContext ctx) {
        userRepository.findById(ctx.providerId()).ifPresent(provider -> {
            String amount = ctx.amount() != null ? ctx.amount().toPlainString() : "0";
            String body = String.format(
                    "%s reservó %s el %s a las %s y declaró el pago por TRANSFERENCIA por $%s. "
                    + "Verificá si la recibiste y confirmá o rechazá el turno.",
                    buildFullName(ctx.clientName(), ctx.clientLastName()),
                    resolveServiceName(ctx.serviceName()),
                    ctx.date().format(DATE_FORMAT),
                    ctx.startTime().format(TIME_FORMAT),
                    amount
            );
            notificationRepository.save(
                    notificationFactory.createWithAction(
                            provider,
                            "Transferencia pendiente de verificación",
                            body,
                            TYPE_TRANSFER_PENDING,
                            ctx.appointmentId()
                    )
            );
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void resolveTransferNotifications(Long appointmentId) {
        List<Notification> pending = notificationRepository
                .findByTypeAndAppointmentIdAndActionRequiredTrue(TYPE_TRANSFER_PENDING, appointmentId);
        pending.forEach(n -> {
            n.setActionRequired(false);
            n.setRead(true);
        });
        notificationRepository.saveAll(pending);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyAppointmentCancelledByClient(
        Long providerId,
        String clientName,
        String clientLastName,
        String serviceName,
        java.time.LocalDate date,
        java.time.LocalTime startTime
        ) {
                notifyAppointmentCancelledByClient(AppointmentNotificationContext.of(
                        providerId, null, clientName, clientLastName, serviceName, date, startTime));
        }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyTransferPending(
        Long providerId,
        Long appointmentId,
        String clientName,
        String clientLastName,
        String serviceName,
        java.time.LocalDate date,
        java.time.LocalTime startTime,
        java.math.BigDecimal amount
        ) {
                notifyTransferPending(new AppointmentNotificationContext(
                        providerId, appointmentId, clientName, clientLastName,
                        serviceName, date, startTime, amount));
        }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyAppointmentBooked(AppointmentNotificationContext ctx, String paymentMethodLabel) {
        userRepository.findById(ctx.providerId()).ifPresent(provider -> {
            String amount = ctx.amount() != null ? "$" + ctx.amount().toPlainString() : "";
            String paymentInfo = paymentMethodLabel != null && !paymentMethodLabel.isBlank()
                    ? " y pagó" + (amount.isBlank() ? "" : " " + amount) + " por " + paymentMethodLabel
                    : "";
            String body = String.format(
                    "%s reservó %s el %s a las %s%s.",
                    buildFullName(ctx.clientName(), ctx.clientLastName()),
                    resolveServiceName(ctx.serviceName()),
                    ctx.date().format(DATE_FORMAT),
                    ctx.startTime().format(TIME_FORMAT),
                    paymentInfo
            );
            notificationRepository.save(
                    notificationFactory.create(provider, "Nueva reserva confirmada", body, TYPE_TURNO)
            );
        });
    }

    @Transactional
    public void markReceiptUploaded(Long appointmentId) {
        notificationRepository
            .findByTypeAndAppointmentIdAndActionRequiredTrue(TYPE_TRANSFER_PENDING, appointmentId)
            .forEach(n -> {
                n.setHasTransferReceipt(true);
                notificationRepository.save(n);
            });
    }

    private static String buildFullName(String firstName, String lastName) {
        return (lastName != null && !lastName.isBlank())
                ? firstName + " " + lastName
                : firstName;
    }

    private static String resolveServiceName(String serviceName) {
        return (serviceName != null) ? serviceName : "un servicio";
    }

    
}