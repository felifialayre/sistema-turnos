package ar.uba.fi.ingsoft1.product_example.user;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = SessionRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class SessionRestControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private UserService userService;
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void postSessionsWithValidCredentialsReturns201WithTokens() throws Exception {
        when(userService.loginUser(any()))
                .thenReturn(Optional.of(new TokenDTO("access-tok", "refresh-tok")));

        mockMvc.perform(post("/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new UserLoginDTO("u@t.com", "validPassword"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("access-tok"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-tok"));
    }

    @Test
    void postSessionsInvalidCredentialsReturns401() throws Exception {
        when(userService.loginUser(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas."));

        mockMvc.perform(post("/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new UserLoginDTO("u@t.com", "wrongPass"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void postSessionsLockedAccountReturns423() throws Exception {
        when(userService.loginUser(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.LOCKED, "Cuenta bloqueada."));

        mockMvc.perform(post("/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new UserLoginDTO("u@t.com", "validPassword"))))
                .andExpect(status().isLocked());
    }

    @Test
    void postSessionsAccountNotConfirmedReturns403() throws Exception {
        when(userService.loginUser(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "Cuenta no confirmada."));

        mockMvc.perform(post("/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new UserLoginDTO("u@t.com", "validPassword"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void postSessionsNoBodyReturns400() throws Exception {
        mockMvc.perform(post("/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postSessionsBlankUsernameOrPasswordReturns400() throws Exception {
        mockMvc.perform(post("/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new UserLoginDTO("", ""))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putSessionsValidRefreshTokenReturns200WithNewTokens() throws Exception {
        when(userService.refresh(any()))
                .thenReturn(Optional.of(new TokenDTO("new-access", "new-refresh")));

        mockMvc.perform(put("/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new RefreshDTO("refresh-tok"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-access"));
    }

    @Test
    void putSessionsInvalidRefreshTokenReturns401() throws Exception {
        when(userService.refresh(any())).thenReturn(Optional.empty());

        mockMvc.perform(put("/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new RefreshDTO("bad-tok"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void putSessionsNoBodyReturns400() throws Exception {
        mockMvc.perform(put("/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andExpect(status().isBadRequest());
    }
}
