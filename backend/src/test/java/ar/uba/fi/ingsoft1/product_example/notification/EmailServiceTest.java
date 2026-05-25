package ar.uba.fi.ingsoft1.product_example.notification;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import jakarta.mail.internet.MimeMessage;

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

    @Test
    void sendPasswordResetEmailForProviderSendsMessage() {
        emailService.sendPasswordResetEmail("prestador@test.com", "TOK", false, "Pedro");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendPasswordResetEmailForClientSendsMessage() {
        emailService.sendPasswordResetEmail("cliente@test.com", "TOK", true, "Ana");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendPasswordResetEmailSwallowsMailException() {
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(MimeMessage.class));

        assertDoesNotThrow(() ->
                emailService.sendPasswordResetEmail("cliente@test.com", "TOK", true, "Ana"));
    }

    @Test
    void sendConfirmationEmailForClientSendsMessage() {
        emailService.sendConfirmationEmail("cliente@test.com", "TOK", true, "Ana");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }
}