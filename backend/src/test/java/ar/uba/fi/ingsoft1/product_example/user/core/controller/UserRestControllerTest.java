package ar.uba.fi.ingsoft1.product_example.user.core.controller;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.user.core.service.UserService;
import ar.uba.fi.ingsoft1.product_example.shared.exception.DuplicateResourceException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class UserRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void registrationSuccessReturns200() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"username":"new@mail.com","password":"pass1234",
                             "nombre":"Test","rubro":"Rubro","role":"USER"}
                        """))
                .andExpect(status().isOk());
    }

    @Test
    void registrationWithDuplicateEmailReturns400() throws Exception {
        when(userService.createUser(any()))
                .thenThrow(new DuplicateResourceException("El email ya se encuentra registrado."));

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
                .andExpect(status().isConflict());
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
    void registrationWithMalformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/users")
                        .content("{")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }
}