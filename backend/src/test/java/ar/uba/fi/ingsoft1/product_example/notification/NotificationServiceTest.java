package ar.uba.fi.ingsoft1.product_example.notification;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserRepository;
import ar.uba.fi.ingsoft1.product_example.user.UserRole;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private UserRepository userRepository;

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

        List<NotificationDTO> result = notificationService.listForCurrentUser();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo("7");
        assertThat(result.get(0).type()).isEqualTo("turno");
        assertThat(result.get(0).read()).isFalse();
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

    private void mockCurrentUser() {
        JwtUserDetails details = new JwtUserDetails("prestador@test.com", UserRole.ADMIN, "x", "Pedro");
        Authentication auth = mock(Authentication.class);
        lenient().when(auth.getPrincipal()).thenReturn(details);
        SecurityContext ctx = mock(SecurityContext.class);
        lenient().when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);
        lenient().when(userRepository.findByUsername("prestador@test.com")).thenReturn(Optional.of(provider));
    }
}
