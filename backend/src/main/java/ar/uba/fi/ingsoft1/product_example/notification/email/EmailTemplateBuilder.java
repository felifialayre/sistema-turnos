package ar.uba.fi.ingsoft1.product_example.notification.email;

class EmailTemplateBuilder {

    private static final String HEADER = """
            <!DOCTYPE html>
            <html>
            <body style="font-family: Arial, sans-serif; background: #f4f4f4; margin: 0; padding: 20px;">
              <div style="max-width: 560px; margin: 0 auto; background: white; border-radius: 12px; overflow: hidden; box-shadow: 0 2px 8px rgba(0,0,0,.08);">
                <div style="background: #1a3a4a; padding: 28px 32px; text-align: center;">
                  <span style="font-size: 28px;">📅</span>
                  <h1 style="color: white; margin: 8px 0 0; font-size: 22px;">TurnosApp</h1>
                </div>
                <div style="padding: 32px;">
            """;

    private static final String FOOTER = """
                </div>
                <div style="background: #f4f4f4; padding: 16px; text-align: center; color: #999; font-size: 12px;">
                  © 2026 TurnosApp · v1.0.0
                </div>
              </div>
            </body>
            </html>
            """;

    private static final String BUTTON_TEMPLATE = """
              <div style="text-align: center; margin: 28px 0;">
                <a href="%s" style="background: #2a9d8f; color: white; padding: 14px 32px; border-radius: 8px; text-decoration: none; font-weight: bold; font-size: 16px;">
                  %s
                </a>
              </div>
            """;

    private static final String IGNORE_NOTE_CLIENT =
            "<p style=\"color: #999; font-size: 13px;\">Si no creaste una cuenta en TurnosApp, podés ignorar este email.</p>";

    private static final String IGNORE_NOTE_RESET =
            "<p style=\"color: #999; font-size: 13px;\">Si no solicitaste restablecer tu contraseña, podés ignorar este email. Tu contraseña no cambiará.</p>";

    String buildClientConfirmation(String nombre, String confirmUrl) {
        String body = """
                  <h2 style="color: #1a3a4a; margin-top: 0;">¡Hola, %s! 👋</h2>
                  <p style="color: #555; line-height: 1.6;">
                    Gracias por registrarte en TurnosApp. Estás a un paso de poder reservar turnos fácilmente, sin llamadas y en segundos.
                  </p>
                  <p style="color: #555; line-height: 1.6;">Confirmá tu cuenta para empezar:</p>
                """.formatted(nombre)
                + BUTTON_TEMPLATE.formatted(confirmUrl, "Confirmar cuenta")
                + IGNORE_NOTE_CLIENT;

        return HEADER + body + FOOTER;
    }

    String buildProviderConfirmation(String nombre, String confirmUrl) {
        String body = """
                  <h2 style="color: #1a3a4a; margin-top: 0;">¡Bienvenido/a, %s! 🎉</h2>
                  <p style="color: #555; line-height: 1.6;">
                    Tu cuenta de prestador fue creada con éxito. Con TurnosApp vas a poder gestionar tu agenda, recibir reservas online y enviar notificaciones automáticas a tus clientes.
                  </p>
                  <p style="color: #555; line-height: 1.6;">Confirmá tu cuenta para comenzar a configurar tu perfil:</p>
                """.formatted(nombre)
                + BUTTON_TEMPLATE.formatted(confirmUrl, "Confirmar cuenta")
                + """
                  <div style="background: #f0f9f8; border-left: 4px solid #2a9d8f; padding: 16px; border-radius: 4px; margin: 20px 0;">
                    <p style="margin: 0; color: #2a9d8f; font-weight: bold;">¿Qué sigue?</p>
                    <ul style="color: #555; margin: 8px 0 0; padding-left: 20px; line-height: 1.8;">
                      <li>Configurá tus servicios y precios</li>
                      <li>Definí tu horario de atención</li>
                      <li>Compartí tu link de reservas con tus clientes</li>
                    </ul>
                  </div>
                """
                + IGNORE_NOTE_CLIENT;

        return HEADER + body + FOOTER;
    }

    String buildPasswordReset(String nombre, String resetUrl) {
        String body = """
                  <h2 style="color: #1a3a4a; margin-top: 0;">Restablecer contraseña</h2>
                  <p style="color: #555; line-height: 1.6;">Hola <strong>%s</strong>, recibimos una solicitud para restablecer la contraseña de tu cuenta.</p>
                  <p style="color: #555; line-height: 1.6;">Hacé click en el botón para crear una nueva contraseña. El enlace es válido por 24 horas.</p>
                """.formatted(nombre)
                + BUTTON_TEMPLATE.formatted(resetUrl, "Restablecer contraseña")
                + IGNORE_NOTE_RESET;

        return HEADER + body + FOOTER;
    }
}