package ar.uba.fi.ingsoft1.product_example.notification;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String apiUrl;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${app.api.url}") String apiUrl
    ) {
        this.mailSender = mailSender;
        this.apiUrl = apiUrl;
    }

    public void sendConfirmationEmail(String to, String token) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom("grupo12ids@gmail.com");
            message.setTo(to);
            message.setSubject("¡Bienvenido/a!");

            String url = apiUrl + "/users/confirm?token=" + token;

            message.setText(
                    "Hola \n\n" +
                            "¡Qué alegría tenerte en nuestra plataforma! Estás a un solo paso de empezar.\n\n" +
                            "Por favor, confirmá tu cuenta haciendo clic acá:\n\n" + url + "\n\n" +
                            "Saludos,\n" +
                            "📅 TurnosApp."
            );

            mailSender.send(message);
            System.out.println("Confirmation email sent to: " + to);

        } catch (MailException e) {
            System.err.println("Failed to send confirmation email: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
