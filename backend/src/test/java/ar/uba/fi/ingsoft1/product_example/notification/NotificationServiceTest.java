package ar.uba.fi.ingsoft1.product_example.notification;

import ar.uba.fi.ingsoft1.product_example.notification.entity.Notification;
import ar.uba.fi.ingsoft1.product_example.notification.repository.NotificationRepository;
import ar.uba.fi.ingsoft1.product_example.notification.service.NotificationService;
import ar.uba.fi.ingsoft1.product_example.notification.dto.NotificationDTO;
import ar.uba.fi.ingsoft1.product_example.notification.dto.NotificationSearchDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Spy;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.notification.service.NotificationFactory;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.shared.PageResponse;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.repository.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private UserRepository userRepository;
    @Spy private NotificationFactory notificationFactory;

    @InjectMocks private NotificationService notificationService;

    private User provider;

    @BeforeEach
    void setUp() {
        provider = new User();
        provider.setId(1L);
        provider.setUsername("prestador@test.com");
        provider.setRole(UserRole.ADMIN);
    }

    @Test
    void notifyAppointmentCancelledByClientStoresNotificationWithAppointmentData() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(provider));

        notificationService.notifyAppointmentCancelledByClient(
                1L, "Juan", "Pérez", "Corte de pelo",
                LocalDate.of(2026, 5, 30), LocalTime.of(15, 30));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();

        assertThat(saved.getProvider()).isSameAs(provider);
        assertThat(saved.getType()).isEqualTo("turno");
        assertThat(saved.isRead()).isFalse();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getBody())
                .contains("Juan Pérez")
                .contains("Corte de pelo")
                .contains("30/05/2026")
                .contains("15:30");
    }

    @Test
    void notifyAppointmentCancelledByClientWithoutLastNameUsesOnlyName() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(provider));

        notificationService.notifyAppointmentCancelledByClient(
                1L, "Juan", null, "Corte de pelo",
                LocalDate.of(2026, 5, 30), LocalTime.of(15, 30));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getBody()).contains("Juan canceló");
    }

    @Test
    void notifyAppointmentCancelledByClientDoesNothingWhenProviderMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        notificationService.notifyAppointmentCancelledByClient(
                99L, "Juan", "Pérez", "Corte de pelo",
                LocalDate.of(2026, 5, 30), LocalTime.of(15, 30));

        verify(notificationRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void notifyAppointmentCancelledByClientWithBlankLastNameUsesOnlyName() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(provider));

        notificationService.notifyAppointmentCancelledByClient(
                1L, "María", "   ", "Manicura",
                LocalDate.of(2026, 6, 15), LocalTime.of(11, 0));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getBody())
                .contains("María canceló")
                .doesNotContain("   ");
    }

    @Test
    void notifyAppointmentCancelledByClientWithNullServiceUsesDefaultText() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(provider));

        notificationService.notifyAppointmentCancelledByClient(
                1L, "Pedro", "López", null,
                LocalDate.of(2026, 7, 20), LocalTime.of(16, 45));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getBody()).contains("un servicio");
    }

    @Test
    void notifyAppointmentCancelledByClientSetsCorrectTitle() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(provider));

        notificationService.notifyAppointmentCancelledByClient(
                1L, "Ana", "García", "Pedicura",
                LocalDate.of(2026, 8, 10), LocalTime.of(9, 30));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("Turno cancelado por el cliente");
    }

    @Test
    void notifyAppointmentCancelledByClientFormatsDateCorrectly() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(provider));

        notificationService.notifyAppointmentCancelledByClient(
                1L, "Luis", "Martínez", "Depilación",
                LocalDate.of(2026, 12, 25), LocalTime.of(8, 0));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getBody())
                .contains("25/12/2026")
                .contains("08:00");
    }

    @Test
    void listForCurrentUserReturnsMappedNotifications() {
        mockCurrentUser();
        Notification notification = new Notification();
        notification.setId(7L);
        notification.setProvider(provider);
        notification.setTitle("Turno cancelado por el cliente");
        notification.setBody("Juan Pérez canceló su turno.");
        notification.setType("turno");
        notification.setRead(false);
        when(notificationRepository.findByProviderOrderByCreatedAtDesc(provider))
                .thenReturn(List.of(notification));

        PageResponse<NotificationDTO> result = notificationService.listForCurrentUser(new NotificationSearchDTO(0, 10, Optional.empty()));

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).id()).isEqualTo("7");
        assertThat(result.content().get(0).type()).isEqualTo("turno");
        assertThat(result.content().get(0).read()).isFalse();
    }

    @Test
    void listForCurrentUserReturnsEmptyListWhenNoNotifications() {
        mockCurrentUser();
        when(notificationRepository.findByProviderOrderByCreatedAtDesc(provider))
                .thenReturn(Collections.emptyList());

        PageResponse<NotificationDTO> result = notificationService.listForCurrentUser(new NotificationSearchDTO(0, 10, Optional.empty()));

        assertThat(result.content()).isEmpty();
    }

    @Test
    void listForCurrentUserReturnsMultipleNotificationsSorted() {
        mockCurrentUser();
        Notification notification1 = createNotification(1L, "Título 1", "Cuerpo 1", false);
        Notification notification2 = createNotification(2L, "Título 2", "Cuerpo 2", true);
        Notification notification3 = createNotification(3L, "Título 3", "Cuerpo 3", false);

        when(notificationRepository.findByProviderOrderByCreatedAtDesc(provider))
                .thenReturn(List.of(notification3, notification2, notification1));

        PageResponse<NotificationDTO> result = notificationService.listForCurrentUser(new NotificationSearchDTO(0, 10, Optional.empty()));

        assertThat(result.content()).hasSize(3);
        assertThat(result.content().get(0).id()).isEqualTo("3");
        assertThat(result.content().get(1).id()).isEqualTo("2");
        assertThat(result.content().get(2).id()).isEqualTo("1");
    }

    @Test
    void listForCurrentUserThrowsUnauthorizedWhenUserNotFound() {
        JwtUserDetails details = new JwtUserDetails("unknown@test.com", UserRole.ADMIN, "x", "Unknown");
        Authentication auth = mock(Authentication.class);
        lenient().when(auth.getPrincipal()).thenReturn(details);
        SecurityContext ctx = mock(SecurityContext.class);
        lenient().when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);
        when(userRepository.findByUsername("unknown@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.listForCurrentUser(new NotificationSearchDTO(0, 10, Optional.empty())))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void markAllReadMarksUnreadNotifications() {
        mockCurrentUser();
        Notification unread = new Notification();
        unread.setRead(false);
        when(notificationRepository.findByProviderAndReadFalse(provider))
                .thenReturn(List.of(unread));

        notificationService.markAllRead();

        assertThat(unread.isRead()).isTrue();
        verify(notificationRepository).saveAll(List.of(unread));
    }

    @Test
    void markAllReadHandlesEmptyList() {
        mockCurrentUser();
        when(notificationRepository.findByProviderAndReadFalse(provider))
                .thenReturn(Collections.emptyList());

        notificationService.markAllRead();

        verify(notificationRepository).saveAll(Collections.emptyList());
    }

    @Test
    void markAllReadMarksMultipleNotifications() {
        mockCurrentUser();
        Notification unread1 = new Notification();
        unread1.setId(1L);
        unread1.setRead(false);
        Notification unread2 = new Notification();
        unread2.setId(2L);
        unread2.setRead(false);
        Notification unread3 = new Notification();
        unread3.setId(3L);
        unread3.setRead(false);

        when(notificationRepository.findByProviderAndReadFalse(provider))
                .thenReturn(List.of(unread1, unread2, unread3));

        notificationService.markAllRead();

        assertThat(unread1.isRead()).isTrue();
        assertThat(unread2.isRead()).isTrue();
        assertThat(unread3.isRead()).isTrue();
        verify(notificationRepository, times(1)).saveAll(List.of(unread1, unread2, unread3));
    }

    @Test
    void markAllReadThrowsUnauthorizedWhenUserNotFound() {
        JwtUserDetails details = new JwtUserDetails("unknown@test.com", UserRole.ADMIN, "x", "Unknown");
        Authentication auth = mock(Authentication.class);
        lenient().when(auth.getPrincipal()).thenReturn(details);
        SecurityContext ctx = mock(SecurityContext.class);
        lenient().when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);
        when(userRepository.findByUsername("unknown@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.markAllRead())
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void notificationDTOMapsAllFieldsCorrectly() {
        mockCurrentUser();
        LocalDateTime createdAt = LocalDateTime.of(2026, 5, 26, 14, 30, 0);
        Notification notification = new Notification();
        notification.setId(99L);
        notification.setProvider(provider);
        notification.setTitle("Test Title");
        notification.setBody("Test Body");
        notification.setType("custom_type");
        notification.setRead(true);
        notification.setCreatedAt(createdAt);

        when(notificationRepository.findByProviderOrderByCreatedAtDesc(provider))
                .thenReturn(List.of(notification));

        PageResponse<NotificationDTO> result = notificationService.listForCurrentUser(new NotificationSearchDTO(0, 10, Optional.empty()));

        assertThat(result.content()).hasSize(1);
        NotificationDTO dto = result.content().get(0);
        assertThat(dto.id()).isEqualTo("99");
        assertThat(dto.title()).isEqualTo("Test Title");
        assertThat(dto.body()).isEqualTo("Test Body");
        assertThat(dto.type()).isEqualTo("custom_type");
        assertThat(dto.read()).isTrue();
        assertThat(dto.date()).isEqualTo(createdAt);
    }

    @Test
    void notifyTransferPendingStoresNotificationWithAllRequiredFields() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(provider));

        notificationService.notifyTransferPending(
                1L, 77L, "Ana", "Gómez", "Corte",
                LocalDate.of(2026, 6, 10), LocalTime.of(14, 30),
                new BigDecimal("1500.50"));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();

        assertThat(saved.getProvider()).isSameAs(provider);
        assertThat(saved.getType()).isEqualTo("transfer_pending");
        assertThat(saved.getTitle()).isEqualTo("Transferencia pendiente de verificación");
        assertThat(saved.isRead()).isFalse();
        assertThat(saved.isActionRequired()).isTrue();
        assertThat(saved.getAppointmentId()).isEqualTo(77L);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getBody())
                .contains("Ana Gómez")
                .contains("Corte")
                .contains("10/06/2026")
                .contains("14:30")
                .contains("1500.5");
    }

    @Test
    void notifyTransferPendingWithoutLastNameUsesOnlyName() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(provider));

        notificationService.notifyTransferPending(
                1L, 1L, "Ana", null, "Corte",
                LocalDate.of(2026, 6, 10), LocalTime.of(14, 30),
                new BigDecimal("500"));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getBody())
                .startsWith("Ana reservó")
                .doesNotContain("null");
    }

    @Test
    void notifyTransferPendingWithBlankLastNameUsesOnlyName() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(provider));

        notificationService.notifyTransferPending(
                1L, 1L, "Ana", "   ", "Corte",
                LocalDate.of(2026, 6, 10), LocalTime.of(14, 30),
                new BigDecimal("500"));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getBody()).startsWith("Ana reservó");
    }

    @Test
    void notifyTransferPendingWithNullServiceFallsBackToDefaultText() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(provider));

        notificationService.notifyTransferPending(
                1L, 1L, "Ana", "Gómez", null,
                LocalDate.of(2026, 6, 10), LocalTime.of(14, 30),
                new BigDecimal("500"));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getBody()).contains("un servicio");
    }

    @Test
    void notifyTransferPendingWithNullAmountUsesZero() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(provider));

        notificationService.notifyTransferPending(
                1L, 1L, "Ana", "Gómez", "Corte",
                LocalDate.of(2026, 6, 10), LocalTime.of(14, 30),
                null);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getBody()).contains("$0");
    }

    @Test
    void notifyTransferPendingDoesNothingWhenProviderMissing() {
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        notificationService.notifyTransferPending(
                404L, 1L, "Ana", "Gómez", "Corte",
                LocalDate.of(2026, 6, 10), LocalTime.of(14, 30),
                new BigDecimal("500"));

        verify(notificationRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void resolveTransferNotificationsMarksMatchingPendingAsResolvedAndRead() {
        Notification pending = new Notification();
        pending.setId(1L);
        pending.setType("transfer_pending");
        pending.setAppointmentId(42L);
        pending.setActionRequired(true);
        pending.setRead(false);

        when(notificationRepository.findByTypeAndAppointmentIdAndActionRequiredTrue("transfer_pending", 42L)).thenReturn(List.of(pending));

        notificationService.resolveTransferNotifications(42L);

        assertThat(pending.isActionRequired()).isFalse();
        assertThat(pending.isRead()).isTrue();
    }

    @Test
    void resolveTransferNotificationsIgnoresOtherAppointmentIds() {
        Notification other = new Notification();
        other.setId(2L);
        other.setType("transfer_pending");
        other.setAppointmentId(99L);
        other.setActionRequired(true);
        other.setRead(false);

        when(notificationRepository.findByTypeAndAppointmentIdAndActionRequiredTrue("transfer_pending", 42L)).thenReturn(Collections.emptyList());

        notificationService.resolveTransferNotifications(42L);

        assertThat(other.isActionRequired()).isTrue();
        assertThat(other.isRead()).isFalse();
    }

    @Test
    void resolveTransferNotificationsIgnoresOtherTypes() {
        Notification turno = new Notification();
        turno.setId(3L);
        turno.setType("turno");
        turno.setAppointmentId(42L);
        turno.setActionRequired(true);
        turno.setRead(false);

        when(notificationRepository.findByTypeAndAppointmentIdAndActionRequiredTrue("transfer_pending", 42L)).thenReturn(Collections.emptyList());

        notificationService.resolveTransferNotifications(42L);

        assertThat(turno.isActionRequired()).isTrue();
        assertThat(turno.isRead()).isFalse();
    }

    @Test
    void resolveTransferNotificationsIgnoresAlreadyResolvedOnes() {
        Notification done = new Notification();
        done.setId(4L);
        done.setType("transfer_pending");
        done.setAppointmentId(42L);
        done.setActionRequired(false);
        done.setRead(true);

        when(notificationRepository.findByTypeAndAppointmentIdAndActionRequiredTrue("transfer_pending", 42L)).thenReturn(Collections.emptyList());

        notificationService.resolveTransferNotifications(42L);

        assertThat(done.isActionRequired()).isFalse();
        assertThat(done.isRead()).isTrue();
    }

    @Test
    void notificationDTOExposesAppointmentIdAndActionRequiredForTransferPending() {
        mockCurrentUser();
        Notification n = new Notification();
        n.setId(55L);
        n.setProvider(provider);
        n.setTitle("Transferencia pendiente de verificación");
        n.setBody("body");
        n.setType("transfer_pending");
        n.setRead(false);
        n.setCreatedAt(LocalDateTime.of(2026, 6, 1, 9, 0));
        n.setAppointmentId(123L);
        n.setActionRequired(true);

        when(notificationRepository.findByProviderOrderByCreatedAtDesc(provider))
                .thenReturn(List.of(n));

        PageResponse<NotificationDTO> result = notificationService.listForCurrentUser(
                new NotificationSearchDTO(0, 10, Optional.empty()));

        NotificationDTO dto = result.content().get(0);
        assertThat(dto.appointmentId()).isEqualTo(123L);
        assertThat(dto.actionRequired()).isTrue();
        assertThat(dto.type()).isEqualTo("transfer_pending");
    }

    private void mockCurrentUser() {
        JwtUserDetails details = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "x", "Pedro");
        Authentication auth = mock(Authentication.class);
        lenient().when(auth.getPrincipal()).thenReturn(details);
        SecurityContext ctx = mock(SecurityContext.class);
        lenient().when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);
        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(provider));
    }

    private Notification createNotification(Long id, String title, String body, boolean read) {
        Notification notification = new Notification();
        notification.setId(id);
        notification.setProvider(provider);
        notification.setTitle(title);
        notification.setBody(body);
        notification.setType("turno");
        notification.setRead(read);
        notification.setCreatedAt(LocalDateTime.now());
        return notification;
    }
}