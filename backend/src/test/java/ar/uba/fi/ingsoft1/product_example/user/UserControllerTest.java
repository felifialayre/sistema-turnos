package ar.uba.fi.ingsoft1.product_example.user;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {UserRestController.class, SessionRestController.class})
@Import({SecurityConfig.class, JwtService.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    private static final String ACCESS_TOKEN   = "access.token.fake";
    private static final String REFRESH_TOKEN  = "refresh-token-fake";
    private static final TokenDTO TOKEN_DTO    = new TokenDTO(ACCESS_TOKEN, REFRESH_TOKEN);

    // ────────────────────────────────────────────────────────────────────────
    // POST /users — Registro
    // ────────────────────────────────────────────────────────────────────────

    @Test
    void registrationSuccessReturns201WithTokens() throws Exception {
        when(userService.createUser(any())).thenReturn(Optional.of(TOKEN_DTO));

        mockMvc.perform(post("/users")
                        .content("""
                            {
                              "username": "nuevo@mail.com",
                              "password": "password123",
                              "nombre": "Juan",
                              "rubro": "Peluquería",
                              "role": "USER"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.accessToken").value(ACCESS_TOKEN),
                        jsonPath("$.refreshToken").value(REFRESH_TOKEN)
                );
    }

    @Test
    void registrationWithDuplicateEmailReturns400() throws Exception {
        when(userService.createUser(any()))
                .thenThrow(new ResponseStatusException(BAD_REQUEST, "El email ya se encuentra registrado."));

        mockMvc.perform(post("/users")
                        .content("""
                            {
                              "username": "existente@mail.com",
                              "password": "password123",
                              "nombre": "Juan",
                              "rubro": "Peluquería",
                              "role": "USER"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationWithoutUsernameReturns400() throws Exception {
        mockMvc.perform(post("/users")
                        .content("""
                            {
                              "password": "password123",
                              "nombre": "Juan",
                              "rubro": "Peluquería",
                              "role": "USER"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationWithBlankUsernameReturns400() throws Exception {
        mockMvc.perform(post("/users")
                        .content("""
                            {
                              "username": "",
                              "password": "password123",
                              "nombre": "Juan",
                              "rubro": "Peluquería",
                              "role": "USER"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationWithoutPasswordReturns400() throws Exception {
        mockMvc.perform(post("/users")
                        .content("""
                            {
                              "username": "nuevo@mail.com",
                              "nombre": "Juan",
                              "rubro": "Peluquería",
                              "role": "USER"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationWithoutNameReturns400() throws Exception {
        mockMvc.perform(post("/users")
                        .content("""
                            {
                              "username": "nuevo@mail.com",
                              "password": "password123",
                              "rubro": "Peluquería",
                              "role": "USER"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationWithoutRubroReturns400() throws Exception {
        mockMvc.perform(post("/users")
                        .content("""
                            {
                              "username": "nuevo@mail.com",
                              "password": "password123",
                              "nombre": "Juan",
                              "role": "USER"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationWithMalformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/users")
                        .content("{")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    // ────────────────────────────────────────────────────────────────────────
    // POST /sessions — Login
    // ────────────────────────────────────────────────────────────────────────

    @Test
    void loginSuccessReturns201WithTokens() throws Exception {
        when(userService.loginUser(any())).thenReturn(Optional.of(TOKEN_DTO));

        mockMvc.perform(post("/sessions")
                        .content("""
                            {
                              "username": "prestador@mail.com",
                              "password": "password123"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.accessToken").value(ACCESS_TOKEN),
                        jsonPath("$.refreshToken").value(REFRESH_TOKEN)
                );
    }

    @Test
    void loginWithInvalidCredentialsReturns401() throws Exception {
        when(userService.loginUser(any()))
                .thenThrow(new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas."));

        mockMvc.perform(post("/sessions")
                        .content("""
                            {
                              "username": "prestador@mail.com",
                              "password": "mala_password"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithLockedAccountReturns423() throws Exception {
        when(userService.loginUser(any()))
                .thenThrow(new ResponseStatusException(LOCKED, "Cuenta bloqueada por 15 min."));

        mockMvc.perform(post("/sessions")
                        .content("""
                            {
                              "username": "prestador@mail.com",
                              "password": "password123"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isLocked());
    }

    @Test
    void loginWithoutUsernameReturns400() throws Exception {
        mockMvc.perform(post("/sessions")
                        .content("""
                            {
                              "password": "password123"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginWithoutPasswordReturns400() throws Exception {
        mockMvc.perform(post("/sessions")
                        .content("""
                            {
                              "username": "prestador@mail.com"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginWithBlankUsernameReturns400() throws Exception {
        mockMvc.perform(post("/sessions")
                        .content("""
                            {
                              "username": "",
                              "password": "password123"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    // ────────────────────────────────────────────────────────────────────────
    // PUT /sessions — Refresh token
    // ────────────────────────────────────────────────────────────────────────

    @Test
    void refreshSuccessReturnsNewTokens() throws Exception {
        when(userService.refresh(any())).thenReturn(Optional.of(TOKEN_DTO));

        mockMvc.perform(put("/sessions")
                        .content("""
                            {
                              "refreshToken": "refresh-token-valido"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.accessToken").value(ACCESS_TOKEN)
                );
    }

    @Test
    void refreshWithInvalidTokenReturns401() throws Exception {
        when(userService.refresh(any())).thenReturn(Optional.empty());

        mockMvc.perform(put("/sessions")
                        .content("""
                            {
                              "refreshToken": "token-invalido"
                            }
                            """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }
}
