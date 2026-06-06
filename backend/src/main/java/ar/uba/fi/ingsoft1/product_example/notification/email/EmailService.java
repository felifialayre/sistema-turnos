package ar.uba.fi.ingsoft1.product_example.notification.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class EmailService {

    private static final String FROM_ADDRESS     = "grupo12ids@gmail.com";
    private static final String SUBJECT_CONFIRM_CLIENT   = "Confirmá tu cuenta en TurnosApp";
    private static final String SUBJECT_CONFIRM_PROVIDER = "¡Bienvenido/a a TurnosApp!";
    private static final String SUBJECT_RESET            = "Restablecer contraseña - TurnosApp";
    private static final String CHARSET                  = "UTF-8";

    private final JavaMailSender       mailSender;
    private final EmailTemplateBuilder templateBuilder;
    private final String               apiUrl;
    private final String               frontendUrl;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${app.api.url}")      String apiUrl,
            @Value("${app.frontend.url}") String frontendUrl
    ) {
        this.mailSender      = mailSender;
        this.templateBuilder = new EmailTemplateBuilder();
        this.apiUrl          = apiUrl;
        this.frontendUrl     = frontendUrl;
    }

    public void sendConfirmationEmail(String to, String token) {
        sendConfirmationEmail(to, token, false, null);
    }

    public void sendConfirmationEmail(String to, String token, boolean isClient, String nombre) {
        String confirmUrl = apiUrl + "/users/confirm?token=" + token;
        String resolvedName = resolveOrDefault(nombre, isClient ? "Cliente" : "Prestador");
        String html = isClient
                ? templateBuilder.buildClientConfirmation(resolvedName, confirmUrl)
                : templateBuilder.buildProviderConfirmation(resolvedName, confirmUrl);
        String subject = isClient ? SUBJECT_CONFIRM_CLIENT : SUBJECT_CONFIRM_PROVIDER;

        sendHtmlEmail(to, subject, html);
    }

    public void sendPasswordResetEmail(String to, String token, boolean isClient, String nombre) {
        String resetUrl = frontendUrl + (isClient ? "/cliente" : "") + "/reset-password?token=" + token;
        String resolvedName = resolveOrDefault(nombre, isClient ? "Cliente" : "Prestador");
        String html = templateBuilder.buildPasswordReset(resolvedName, resetUrl);

        sendHtmlEmail(to, SUBJECT_RESET, html);
    }

    private void sendHtmlEmail(String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, CHARSET);
            helper.setFrom(FROM_ADDRESS);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.debug("Email sent to {} with subject '{}'", to, subject);
        } catch (MailException | MessagingException e) {
            log.error("Failed to send email to {} — subject '{}': {}", to, subject, e.getMessage());
        }
    }

    private static String resolveOrDefault(String value, String defaultValue) {
        return (value != null && !value.isBlank()) ? value : defaultValue;
    }
}