package ar.uba.fi.ingsoft1.product_example.notification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private EmailService emailService;

    private final String dummyApiUrl = "http://localhost:8080";

    @BeforeEach
    void setUp() {
        emailService = new EmailService(mailSender, dummyApiUrl);
    }

    @Test
    void sendConfirmationEmailSucceeds() {
        String to = "cliente@test.com";
        String token = "secret-token-123";

        emailService.sendConfirmationEmail(to, token);

        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(messageCaptor.capture());

        SimpleMailMessage sentMessage = messageCaptor.getValue();
        
        assertEquals("grupo12ids@gmail.com", sentMessage.getFrom());
        assertNotNull(sentMessage.getTo());
        assertEquals(to, sentMessage.getTo()[0]);
        assertEquals("¡Bienvenido/a!", sentMessage.getSubject());
        
        String expectedUrl = dummyApiUrl + "/users/confirm?token=" + token;
        assertTrue(Objects.requireNonNull(sentMessage.getText()).contains(expectedUrl));
    }

    @Test
    void sendConfirmationEmailCatchesMailException() {
        String to = "cliente@test.com";
        String token = "secret-token-123";

        doThrow(new MailSendException("Simulated SMTP connection failure"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        assertDoesNotThrow(() -> emailService.sendConfirmationEmail(to, token));

        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }
}
