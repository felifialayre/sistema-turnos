package ar.uba.fi.ingsoft1.product_example.notification;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

import ar.uba.fi.ingsoft1.product_example.notification.entity.Notification;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

class NotificationTest {

    @Test
    void defaultConstructorCreatesEmptyNotification() {
        Notification notification = new Notification();

        assertThat(notification.getId()).isNull();
        assertThat(notification.getProvider()).isNull();
        assertThat(notification.getTitle()).isNull();
        assertThat(notification.getBody()).isNull();
        assertThat(notification.getType()).isNull();
        assertThat(notification.isRead()).isFalse();
        assertThat(notification.getCreatedAt()).isNull();
    }

    @Test
    void allArgsConstructorSetsAllFields() {
        User provider = createProvider();
        LocalDateTime createdAt = LocalDateTime.of(2026, 5, 26, 14, 30, 0);

        Notification notification = new Notification(
                1L, provider, "Title", "Body", "turno", true, createdAt, null, false, false
        );

        assertThat(notification.getId()).isEqualTo(1L);
        assertThat(notification.getProvider()).isEqualTo(provider);
        assertThat(notification.getTitle()).isEqualTo("Title");
        assertThat(notification.getBody()).isEqualTo("Body");
        assertThat(notification.getType()).isEqualTo("turno");
        assertThat(notification.isRead()).isTrue();
        assertThat(notification.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    void settersAndGettersWorkCorrectly() {
        Notification notification = new Notification();
        User provider = createProvider();
        LocalDateTime now = LocalDateTime.now();

        notification.setId(99L);
        notification.setProvider(provider);
        notification.setTitle("Test Title");
        notification.setBody("Test Body");
        notification.setType("sistema");
        notification.setRead(true);
        notification.setCreatedAt(now);

        assertThat(notification.getId()).isEqualTo(99L);
        assertThat(notification.getProvider()).isEqualTo(provider);
        assertThat(notification.getTitle()).isEqualTo("Test Title");
        assertThat(notification.getBody()).isEqualTo("Test Body");
        assertThat(notification.getType()).isEqualTo("sistema");
        assertThat(notification.isRead()).isTrue();
        assertThat(notification.getCreatedAt()).isEqualTo(now);
    }

    @Test
    void readDefaultsToFalse() {
        Notification notification = new Notification();

        assertThat(notification.isRead()).isFalse();
    }

    @Test
    void setReadToTrue() {
        Notification notification = new Notification();
        notification.setRead(true);

        assertThat(notification.isRead()).isTrue();
    }

    @Test
    void setReadToFalse() {
        Notification notification = new Notification();
        notification.setRead(true);
        notification.setRead(false);

        assertThat(notification.isRead()).isFalse();
    }

    @Test
    void titleMaxLength() {
        Notification notification = new Notification();
        String maxTitle = "A".repeat(150);

        notification.setTitle(maxTitle);

        assertThat(notification.getTitle()).hasSize(150);
    }

    @Test
    void bodyMaxLength() {
        Notification notification = new Notification();
        String maxBody = "B".repeat(500);

        notification.setBody(maxBody);

        assertThat(notification.getBody()).hasSize(500);
    }

    @Test
    void typeMaxLength() {
        Notification notification = new Notification();
        String maxType = "C".repeat(30);

        notification.setType(maxType);

        assertThat(notification.getType()).hasSize(30);
    }

    @Test
    void providerRelationship() {
        User provider = createProvider();
        provider.setId(42L);
        provider.setUsername("provider@test.com");

        Notification notification = new Notification();
        notification.setProvider(provider);

        assertThat(notification.getProvider()).isNotNull();
        assertThat(notification.getProvider().getId()).isEqualTo(42L);
        assertThat(notification.getProvider().getUsername()).isEqualTo("provider@test.com");
    }

    @Test
    void equalsAndHashCode() {
        User provider = createProvider();
        LocalDateTime time = LocalDateTime.of(2026, 5, 26, 10, 0, 0);

        Notification n1 = new Notification(1L, provider, "Title", "Body", "turno", false, time, null, false, false);
        Notification n2 = new Notification(1L, provider, "Title", "Body", "turno", false, time, null, false, false);

        assertThat(n1).isEqualTo(n2);
        assertThat(n1.hashCode()).isEqualTo(n2.hashCode());
    }

    @Test
    void notEqualsWithDifferentId() {
        User provider = createProvider();
        LocalDateTime time = LocalDateTime.now();

        Notification n1 = new Notification(1L, provider, "Title", "Body", "turno", false, time, null, false, false);
        Notification n2 = new Notification(2L, provider, "Title", "Body", "turno", false, time, null, false, false);

        assertThat(n1).isNotEqualTo(n2);
    }

    @Test
    void toStringContainsRelevantInfo() {
        User provider = createProvider();
        Notification notification = new Notification();
        notification.setId(1L);
        notification.setTitle("Test Notification");
        notification.setProvider(provider);

        String toString = notification.toString();

        assertThat(toString).contains("1");
        assertThat(toString).contains("Test Notification");
    }

    @Test
    void supportsDifferentNotificationTypes() {
        Notification turnoNotification = new Notification();
        turnoNotification.setType("turno");

        Notification reservaNotification = new Notification();
        reservaNotification.setType("reserva");

        Notification sistemaNotification = new Notification();
        sistemaNotification.setType("sistema");

        Notification alertaNotification = new Notification();
        alertaNotification.setType("alerta");

        assertThat(turnoNotification.getType()).isEqualTo("turno");
        assertThat(reservaNotification.getType()).isEqualTo("reserva");
        assertThat(sistemaNotification.getType()).isEqualTo("sistema");
        assertThat(alertaNotification.getType()).isEqualTo("alerta");
    }

    @Test
    void createdAtPrecision() {
        LocalDateTime precise = LocalDateTime.of(2026, 12, 31, 23, 59, 59, 999999999);
        Notification notification = new Notification();
        notification.setCreatedAt(precise);

        assertThat(notification.getCreatedAt()).isEqualTo(precise);
    }

    @Test
    void handleNullProvider() {
        Notification notification = new Notification();
        notification.setProvider(null);

        assertThat(notification.getProvider()).isNull();
    }

    @Test
    void handleNullCreatedAt() {
        Notification notification = new Notification();
        notification.setCreatedAt(null);

        assertThat(notification.getCreatedAt()).isNull();
    }

    @Test
    void specialCharactersInTitleAndBody() {
        Notification notification = new Notification();
        notification.setTitle("Título con acentos: áéíóú ñ <>&");
        notification.setBody("Cuerpo con emojis 🎉 y caracteres especiales: <script>alert('xss')</script>");

        assertThat(notification.getTitle()).isEqualTo("Título con acentos: áéíóú ñ <>&");
        assertThat(notification.getBody()).contains("🎉");
        assertThat(notification.getBody()).contains("<script>");
    }

    private User createProvider() {
        User provider = new User();
        provider.setId(1L);
        provider.setUsername("provider@test.com");
        provider.setRole(UserRole.ADMIN);
        return provider;
    }
}
