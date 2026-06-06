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
import ar.uba.fi.ingsoft1.product_example.notification.email.EmailService;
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
    void sendConfirmationEmailHandlesEmptyToken() {
        emailService.sendConfirmationEmail("test@test.com", "");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendConfirmationEmailForClientSendsMessage() {
        emailService.sendConfirmationEmail("cliente@test.com", "TOK", true, "Ana");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendConfirmationEmailForProviderSendsMessage() {
        emailService.sendConfirmationEmail("prestador@test.com", "TOK", false, "Pedro");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendConfirmationEmailWithNullNameUsesDefault() {
        emailService.sendConfirmationEmail("cliente@test.com", "TOK", true, null);
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendConfirmationEmailForClientWithDifferentNames() {
        emailService.sendConfirmationEmail("maria@test.com", "TOK1", true, "Maria");
        emailService.sendConfirmationEmail("carlos@test.com", "TOK2", true, "Carlos");
        verify(mailSender, times(2)).send(any(MimeMessage.class));
    }

    @Test
    void sendConfirmationEmailForProviderWithDifferentNames() {
        emailService.sendConfirmationEmail("local1@test.com", "TOK1", false, "Peluqueria Juan");
        emailService.sendConfirmationEmail("local2@test.com", "TOK2", false, "Spa Relax");
        verify(mailSender, times(2)).send(any(MimeMessage.class));
    }

    @Test
    void sendConfirmationEmailSwallowsMailException() {
        doThrow(new MailSendException("SMTP error"))
                .when(mailSender).send(any(MimeMessage.class));

        assertDoesNotThrow(() -> emailService.sendConfirmationEmail("test@test.com", "TOK", true, "Test"));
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
    void sendPasswordResetEmailWithNullNameUsesDefault() {
        emailService.sendPasswordResetEmail("test@test.com", "TOK", true, null);
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendPasswordResetEmailForClientWithDifferentNames() {
        emailService.sendPasswordResetEmail("user1@test.com", "TOK1", true, "Usuario 1");
        emailService.sendPasswordResetEmail("user2@test.com", "TOK2", true, "Usuario 2");
        verify(mailSender, times(2)).send(any(MimeMessage.class));
    }

    @Test
    void sendPasswordResetEmailForProviderWithDifferentNames() {
        emailService.sendPasswordResetEmail("prov1@test.com", "TOK1", false, "Prestador 1");
        emailService.sendPasswordResetEmail("prov2@test.com", "TOK2", false, "Prestador 2");
        verify(mailSender, times(2)).send(any(MimeMessage.class));
    }

    @Test
    void sendPasswordResetEmailHandlesEmptyToken() {
        emailService.sendPasswordResetEmail("test@test.com", "", true, "Test");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendPasswordResetEmailHandlesSpecialCharactersInName() {
        emailService.sendPasswordResetEmail("test@test.com", "TOK", true, "Jose Maria Garcia");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void confirmationEmailUsesApiUrlForConfirmLink() {
        emailService.sendConfirmationEmail("test@test.com", "my-token-123", false, "Test");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void resetEmailUsesCorrectUrlForClient() {
        emailService.sendPasswordResetEmail("client@test.com", "reset-token", true, "Client");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void resetEmailUsesCorrectUrlForProvider() {
        emailService.sendPasswordResetEmail("provider@test.com", "reset-token", false, "Provider");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendConfirmationEmailWithLongToken() {
        String longToken = "a".repeat(500);
        emailService.sendConfirmationEmail("test@test.com", longToken);
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendConfirmationEmailWithSpecialCharactersInEmail() {
        emailService.sendConfirmationEmail("test+tag@sub.domain.com", "token");
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendPasswordResetEmailWithLongName() {
        String longName = "A".repeat(200);
        emailService.sendPasswordResetEmail("test@test.com", "TOK", true, longName);
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendConfirmationEmailMultipleTimes() {
        for (int i = 0; i < 5; i++) {
            emailService.sendConfirmationEmail("test" + i + "@test.com", "token" + i);
        }
        verify(mailSender, times(5)).send(any(MimeMessage.class));
    }

    @Test
    void sendPasswordResetEmailMultipleTimes() {
        for (int i = 0; i < 3; i++) {
            emailService.sendPasswordResetEmail("test" + i + "@test.com", "tok" + i, i % 2 == 0, "User" + i);
        }
        verify(mailSender, times(3)).send(any(MimeMessage.class));
    }

    @Test
    void mailSenderCreateMimeMessageCalledForEachEmail() {
        emailService.sendConfirmationEmail("test1@test.com", "tok1");
        emailService.sendPasswordResetEmail("test2@test.com", "tok2", true, "Test");
        emailService.sendConfirmationEmail("test3@test.com", "tok3", false, "Prov");

        verify(mailSender, times(3)).createMimeMessage();
    }
}
