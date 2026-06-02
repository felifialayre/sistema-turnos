package ar.uba.fi.ingsoft1.product_example.notification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public PageResponse<NotificationDTO> listForCurrentUser(NotificationSearchDTO filter) {
        User user = getCurrentUser();
        List<NotificationDTO> allItems = notificationRepository.findByProviderOrderByCreatedAtDesc(user)
                .stream()
                .map(NotificationDTO::from)
                .toList();

        long totalElements = allItems.size();
        int startIdx = filter.page() * filter.size();
        int endIdx = Math.min(startIdx + filter.size(), allItems.size());

        List<NotificationDTO> pageContent = allItems.subList(startIdx, endIdx);
        return PageResponse.of(pageContent, filter.page(), filter.size(), totalElements);
    }

    @Transactional
    public void markAllRead() {
        User user = getCurrentUser();
        List<Notification> unread = notificationRepository.findByProviderAndReadFalse(user);
        unread.forEach(notification -> notification.setRead(true));
        notificationRepository.saveAll(unread);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyAppointmentCancelledByClient(
            Long providerId,
            String clientName,
            String clientLastName,
            String serviceName,
            LocalDate date,
            LocalTime startTime
    ) {
        User provider = userRepository.findById(providerId).orElse(null);
        if (provider == null) {
            return;
        }

        String fullName = clientLastName != null && !clientLastName.isBlank()
                ? clientName + " " + clientLastName
                : clientName;
        String service = serviceName != null ? serviceName : "un servicio";
        String body = String.format(
                "%s canceló su turno de %s del %s a las %s.",
                fullName,
                service,
                date.format(DATE_FORMAT),
                startTime.format(TIME_FORMAT)
        );

        Notification notification = new Notification();
        notification.setProvider(provider);
        notification.setTitle("Turno cancelado por el cliente");
        notification.setBody(body);
        notification.setType("turno");
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(notification);
    }

        @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyTransferPending(
            Long providerId,
            Long appointmentId,
            String clientName,
            String clientLastName,
            String serviceName,
            LocalDate date,
            LocalTime startTime,
            java.math.BigDecimal amount
    ) {
        User provider = userRepository.findById(providerId).orElse(null);
        if (provider == null) return;

        String fullName = clientLastName != null && !clientLastName.isBlank()
                ? clientName + " " + clientLastName : clientName;
        String service = serviceName != null ? serviceName : "un servicio";
        String body = String.format(
                "%s reservó %s el %s a las %s y declaró el pago por TRANSFERENCIA por $%s. " +
                "Verificá si la recibiste y confirmá o rechazá el turno.",
                fullName, service, date.format(DATE_FORMAT), startTime.format(TIME_FORMAT),
                amount == null ? "0" : amount.toPlainString()
        );

        Notification n = new Notification();
        n.setProvider(provider);
        n.setTitle("Transferencia pendiente de verificación");
        n.setBody(body);
        n.setType("transfer_pending");
        n.setRead(false);
        n.setCreatedAt(LocalDateTime.now());
        n.setAppointmentId(appointmentId);
        n.setActionRequired(true);
        notificationRepository.save(n);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void resolveTransferNotifications(Long appointmentId) {
        notificationRepository.findAll().stream()
            .filter(n -> "transfer_pending".equals(n.getType())
                      && appointmentId.equals(n.getAppointmentId())
                      && n.isActionRequired())
            .forEach(n -> { n.setActionRequired(false); n.setRead(true); });
    }

    private User getCurrentUser() {
        JwtUserDetails userDetails = (JwtUserDetails) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        return userRepository.findByUsername(userDetails.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
