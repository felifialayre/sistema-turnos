package ar.uba.fi.ingsoft1.product_example.user.auth.controller;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.ForgotPasswordDTO;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.ResetPasswordDTO;
import ar.uba.fi.ingsoft1.product_example.user.auth.service.PasswordResetService;
import ar.uba.fi.ingsoft1.product_example.shared.exception.InvalidDomainException;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = PasswordResetController.class)
@Import({SecurityConfig.class, JwtService.class})
class PasswordResetControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private PasswordResetService passwordResetService;

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void forgotPasswordAlwaysReturns200WithGenericMessage() throws Exception {
        doNothing().when(passwordResetService).requestReset(anyString());

        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new ForgotPasswordDTO("cualquiera@test.com"))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Si el email")));
    }

    @Test
    void resetPasswordWithValidTokenReturns200() throws Exception {
        doNothing().when(passwordResetService).resetPassword(eq("VALID"), eq("nuevoPass123"));

        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new ResetPasswordDTO("VALID", "nuevoPass123"))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Contraseña actualizada")));
    }

    @Test
    void resetPasswordWithMalformedTokenReturns400() throws Exception {
        doThrow(new InvalidDomainException("Token inválido o expirado."))
            .when(passwordResetService).resetPassword(eq("INVALID"), eq("nuevoPass123"));

        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new ResetPasswordDTO("INVALID", "nuevoPass123"))))
                .andExpect(status().isBadRequest());
    }
}