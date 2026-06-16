package ar.uba.fi.ingsoft1.product_example.notification;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

import ar.uba.fi.ingsoft1.product_example.notification.dto.NotificationDTO;
import ar.uba.fi.ingsoft1.product_example.notification.entity.Notification;
import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

class NotificationDTOTest {

    @Test
    void fromMapsAllFieldsCorrectly() {
        User provider = new User();
        provider.setId(1L);
        provider.setUsername("test@test.com");
        provider.setRole(UserRole.ADMIN);

        LocalDateTime createdAt = LocalDateTime.of(2026, 5, 26, 14, 30, 0);

        Notification notification = new Notification();
        notification.setId(99L);
        notification.setProvider(provider);
        notification.setTitle("Test Title");
        notification.setBody("Test Body");
        notification.setType("turno");
        notification.setRead(false);
        notification.setCreatedAt(createdAt);

        NotificationDTO dto = NotificationDTO.from(notification);

        assertThat(dto.id()).isEqualTo("99");
        assertThat(dto.title()).isEqualTo("Test Title");
        assertThat(dto.body()).isEqualTo("Test Body");
        assertThat(dto.type()).isEqualTo("turno");
        assertThat(dto.read()).isFalse();
        assertThat(dto.date()).isEqualTo(createdAt);
    }

    @Test
    void fromConvertsIdToString() {
        Notification notification = createNotification(12345L);

        NotificationDTO dto = NotificationDTO.from(notification);

        assertThat(dto.id()).isEqualTo("12345");
        assertThat(dto.id()).isInstanceOf(String.class);
    }

    @Test
    void fromHandlesReadTrue() {
        Notification notification = createNotification(1L);
        notification.setRead(true);

        NotificationDTO dto = NotificationDTO.from(notification);

        assertThat(dto.read()).isTrue();
    }

    @Test
    void fromHandlesReadFalse() {
        Notification notification = createNotification(1L);
        notification.setRead(false);

        NotificationDTO dto = NotificationDTO.from(notification);

        assertThat(dto.read()).isFalse();
    }

    @Test
    void fromHandlesDifferentTypes() {
        Notification turnoNotification = createNotification(1L);
        turnoNotification.setType("turno");

        Notification reservaNotification = createNotification(2L);
        reservaNotification.setType("reserva");

        Notification sistemaNotification = createNotification(3L);
        sistemaNotification.setType("sistema");

        assertThat(NotificationDTO.from(turnoNotification).type()).isEqualTo("turno");
        assertThat(NotificationDTO.from(reservaNotification).type()).isEqualTo("reserva");
        assertThat(NotificationDTO.from(sistemaNotification).type()).isEqualTo("sistema");
    }

    @Test
    void fromPreservesExactTimestamp() {
        LocalDateTime exactTime = LocalDateTime.of(2026, 12, 31, 23, 59, 59);
        Notification notification = createNotification(1L);
        notification.setCreatedAt(exactTime);

        NotificationDTO dto = NotificationDTO.from(notification);

        assertThat(dto.date()).isEqualTo(exactTime);
        assertThat(dto.date().getYear()).isEqualTo(2026);
        assertThat(dto.date().getMonthValue()).isEqualTo(12);
        assertThat(dto.date().getDayOfMonth()).isEqualTo(31);
        assertThat(dto.date().getHour()).isEqualTo(23);
        assertThat(dto.date().getMinute()).isEqualTo(59);
        assertThat(dto.date().getSecond()).isEqualTo(59);
    }

    @Test
    void fromHandlesLongTitle() {
        String longTitle = "A".repeat(150);
        Notification notification = createNotification(1L);
        notification.setTitle(longTitle);

        NotificationDTO dto = NotificationDTO.from(notification);

        assertThat(dto.title()).isEqualTo(longTitle);
        assertThat(dto.title().length()).isEqualTo(150);
    }

    @Test
    void fromHandlesLongBody() {
        String longBody = "B".repeat(500);
        Notification notification = createNotification(1L);
        notification.setBody(longBody);

        NotificationDTO dto = NotificationDTO.from(notification);

        assertThat(dto.body()).isEqualTo(longBody);
        assertThat(dto.body().length()).isEqualTo(500);
    }

    @Test
    void fromHandlesSpecialCharactersInText() {
        Notification notification = createNotification(1L);
        notification.setTitle("Título con acentos: áéíóú ñ");
        notification.setBody("Cuerpo con emojis: 🎉 y símbolos: <>&\"'");

        NotificationDTO dto = NotificationDTO.from(notification);

        assertThat(dto.title()).isEqualTo("Título con acentos: áéíóú ñ");
        assertThat(dto.body()).isEqualTo("Cuerpo con emojis: 🎉 y símbolos: <>&\"'");
    }

    @Test
    void recordEquality() {
        LocalDateTime time = LocalDateTime.of(2026, 5, 26, 10, 0, 0);

        NotificationDTO dto1 = new NotificationDTO("1", "Title", "Body", time, false, "turno", null, false, false);
        NotificationDTO dto2 = new NotificationDTO("1", "Title", "Body", time, false, "turno", null, false, false);

        assertThat(dto1).isEqualTo(dto2);
        assertThat(dto1.hashCode()).isEqualTo(dto2.hashCode());
    }

    @Test
    void recordInequality() {
        LocalDateTime time = LocalDateTime.of(2026, 5, 26, 10, 0, 0);

        NotificationDTO dto1 = new NotificationDTO("1", "Title", "Body", time, false, "turno", null, false, false);
        NotificationDTO dto2 = new NotificationDTO("2", "Title", "Body", time, false, "turno", null, false, false);

        assertThat(dto1).isNotEqualTo(dto2);
    }

    @Test
    void recordAccessors() {
        LocalDateTime time = LocalDateTime.of(2026, 5, 26, 10, 0, 0);
        NotificationDTO dto = new NotificationDTO("42", "My Title", "My Body", time, true, "reserva", null, false, false);

        assertThat(dto.id()).isEqualTo("42");
        assertThat(dto.title()).isEqualTo("My Title");
        assertThat(dto.body()).isEqualTo("My Body");
        assertThat(dto.date()).isEqualTo(time);
        assertThat(dto.read()).isTrue();
        assertThat(dto.type()).isEqualTo("reserva");
    }

    private Notification createNotification(Long id) {
        User provider = new User();
        provider.setId(1L);
        provider.setUsername("test@test.com");
        provider.setRole(UserRole.ADMIN);

        Notification notification = new Notification();
        notification.setId(id);
        notification.setProvider(provider);
        notification.setTitle("Default Title");
        notification.setBody("Default Body");
        notification.setType("turno");
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());
        return notification;
    }
}
