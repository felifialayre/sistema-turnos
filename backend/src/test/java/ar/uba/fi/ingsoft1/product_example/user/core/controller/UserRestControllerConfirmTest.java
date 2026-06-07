package ar.uba.fi.ingsoft1.product_example.user.core.controller;

import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.user.core.service.UserService;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.TokenDTO;

@WebMvcTest(controllers = UserRestController.class)
@Import({SecurityConfig.class, JwtService.class, UserRestControllerConfirmTest.TestFrontendUrlConfig.class})
class UserRestControllerConfirmTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private UserService userService;

    @TestConfiguration
    static class TestFrontendUrlConfig {
        @Bean
        String frontendUrl() {
            return "http://localhost:20000";
        }
    }

    @Test
    void confirm_validToken_redirectsToEmailConfirmedWithTokens() throws Exception {
        when(userService.confirmUser("good-token"))
                .thenReturn(new TokenDTO("access-tok", "refresh-tok"));

        mockMvc.perform(get("/users/confirm").param("token", "good-token"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location",
                        "http://localhost:20000/email-confirmed?access=access-tok&refresh=refresh-tok"));
    }

    @Test
    void confirm_tokenReused_redirectsToAlreadyConfirmedError() throws Exception {
        when(userService.confirmUser("reused-token"))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "La cuenta ya fue confirmada anteriormente."));

        mockMvc.perform(get("/users/confirm").param("token", "reused-token"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location",
                        "http://localhost:20000/email-confirmed?error=already_confirmed"));
    }

    @Test
    void confirm_invalidOrUnauthorizedToken_redirectsToInvalidTokenError() throws Exception {
        when(userService.confirmUser("bad-token"))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        mockMvc.perform(get("/users/confirm").param("token", "bad-token"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location",
                        "http://localhost:20000/email-confirmed?error=invalid_token"));
    }

    @Test
    void confirm_userNotFound_redirectsToInvalidTokenError() throws Exception {
        when(userService.confirmUser("orphan-token"))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));

        mockMvc.perform(get("/users/confirm").param("token", "orphan-token"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location",
                        "http://localhost:20000/email-confirmed?error=invalid_token"));
    }

    @Test
    void confirm_withoutTokenParam_returns400() throws Exception {
        mockMvc.perform(get("/users/confirm"))
                .andExpect(status().isBadRequest());
    }
}