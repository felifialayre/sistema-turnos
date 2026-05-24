package ar.uba.fi.ingsoft1.product_example.notification;

import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private MimeMessage mimeMessage;

    private EmailService emailService;

    private final String testApiUrl = "http://localhost:8080";
    private final String testFrontendUrl = "http://localhost:5173";

    @BeforeEach
    void setUp() {
        emailService = new EmailService(mailSender, testApiUrl, testFrontendUrl);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
    }

    @Test
    void sendConfirmationEmailSucceeds() {
        emailService.sendConfirmationEmail("cliente@test.com", "secret-token-123");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendConfirmationEmailCatchesMailException() {
        doThrow(new MailSendException("Simulated SMTP failure"))
                .when(mailSender).send(any(MimeMessage.class));

        assertDoesNotThrow(() -> emailService.sendConfirmationEmail("cliente@test.com", "token"));
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }
}
