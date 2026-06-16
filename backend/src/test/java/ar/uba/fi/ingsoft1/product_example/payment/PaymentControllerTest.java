package ar.uba.fi.ingsoft1.product_example.payment;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.payment.controller.PaymentController;
import ar.uba.fi.ingsoft1.product_example.payment.dto.MockPaymentRequestDTO;
import ar.uba.fi.ingsoft1.product_example.payment.dto.MockPaymentResponseDTO;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;
import ar.uba.fi.ingsoft1.product_example.payment.service.PaymentService;
import ar.uba.fi.ingsoft1.product_example.payment.service.WalletService;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@WebMvcTest(controllers = PaymentController.class)
@Import({SecurityConfig.class, JwtService.class})
class PaymentControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private PaymentService paymentService;
    @MockitoBean private WalletService walletService;

    private RequestPostProcessor jwtUser(String username) {
        JwtUserDetails details = new JwtUserDetails(username, UserRole.ADMIN, "rubro", "User");
        return authentication(new UsernamePasswordAuthenticationToken(
                details, "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    }

    @Test
    void postCharge_withExplicitPayerEmail_returns200() throws Exception {
        when(paymentService.processPayment(eq("ana@mail.com"), any(MockPaymentRequestDTO.class)))
                .thenReturn(new MockPaymentResponseDTO(
                        "MOCK-ABC", PaymentResultStatus.APPROVED, new BigDecimal("500"),
                        "APRO", new BigDecimal("0"), "Pago aprobado"));

        mockMvc.perform(post("/payments/mock/charge")
                        .param("payerEmail", "ana@mail.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"amount": 500, "cardCode": "APRO", "appointmentId": 1}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.externalId").value("MOCK-ABC"));
    }

    @Test
    void postCharge_withAuthAndWithoutPayerEmail_usesJwtUsername() throws Exception {
        when(paymentService.processPayment(eq("user@test.com"), any(MockPaymentRequestDTO.class)))
                .thenReturn(new MockPaymentResponseDTO(
                        "MOCK-X", PaymentResultStatus.APPROVED, new BigDecimal("200"),
                        null, new BigDecimal("800"), "ok"));

        mockMvc.perform(post("/payments/mock/charge")
                        .with(jwtUser("user@test.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"amount": 200}
                            """))
                .andExpect(status().isOk());
        verify(paymentService).processPayment(eq("user@test.com"), any(MockPaymentRequestDTO.class));
    }

    @Test
    void postCharge_withoutAuthAndWithoutPayerEmail_returns400() throws Exception {
        mockMvc.perform(post("/payments/mock/charge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"amount": 200}
                            """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postCharge_amountMissing_returns400() throws Exception {
        mockMvc.perform(post("/payments/mock/charge")
                        .param("payerEmail", "ana@mail.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"cardCode": "APRO"}
                            """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postCharge_negativeAmount_returns400() throws Exception {
        mockMvc.perform(post("/payments/mock/charge")
                        .param("payerEmail", "ana@mail.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"amount": -100}
                            """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getWallet_withPayerEmail_returnsWallet() throws Exception {
        Wallet w = new Wallet("ana@mail.com", new BigDecimal("250"));
        when(walletService.getOrCreateWallet("ana@mail.com")).thenReturn(w);

        mockMvc.perform(get("/payments/mock/wallet").param("payerEmail", "ana@mail.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@mail.com"))
                .andExpect(jsonPath("$.balance").value(250));
    }

    @Test
    void getWallet_withAuth_returnsWalletDtoForCurrentUser() throws Exception {
        Wallet w = new Wallet("ana@mail.com", new BigDecimal("250"));
        when(walletService.getOrCreateWallet("ana@mail.com")).thenReturn(w);

        mockMvc.perform(get("/payments/mock/wallet").with(jwtUser("ana@mail.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@mail.com"))
                .andExpect(jsonPath("$.balance").value(250));
    }

    @Test
    void getWallet_withoutAuthOrEmail_returns400() throws Exception {
        mockMvc.perform(get("/payments/mock/wallet"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postTopUp_withPayerEmail_returnsUpdatedWallet() throws Exception {
        Wallet w = new Wallet("ana@mail.com", new BigDecimal("500"));
        when(walletService.topUp("ana@mail.com", new BigDecimal("500"))).thenReturn(w);

        mockMvc.perform(post("/payments/mock/wallet/topup")
                        .param("payerEmail", "ana@mail.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"amount": 500}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(500));
    }

    @Test
    void postTopUp_withoutAuthOrEmail_returns400() throws Exception {
        mockMvc.perform(post("/payments/mock/wallet/topup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"amount": 500}
                            """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postTopUp_withValidAmount_returnsUpdatedWallet() throws Exception {
        Wallet w = new Wallet("ana@mail.com", new BigDecimal("500"));
        when(walletService.topUp("ana@mail.com", new BigDecimal("500"))).thenReturn(w);

        mockMvc.perform(post("/payments/mock/wallet/topup")
                        .with(jwtUser("ana@mail.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"amount": 500}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(500));
    }

    @Test
    void postTopUp_withZeroAmount_returns400() throws Exception {
        mockMvc.perform(post("/payments/mock/wallet/topup")
                        .with(jwtUser("ana@mail.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"amount": 0}
                            """))
                .andExpect(status().isBadRequest());
    }
}