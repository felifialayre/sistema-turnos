package ar.uba.fi.ingsoft1.product_example.payment.controller;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.payment.dto.MockPaymentRequestDTO;
import ar.uba.fi.ingsoft1.product_example.payment.dto.MockPaymentResponseDTO;
import ar.uba.fi.ingsoft1.product_example.payment.dto.WalletDTO;
import ar.uba.fi.ingsoft1.product_example.payment.service.PaymentService;
import ar.uba.fi.ingsoft1.product_example.payment.service.WalletService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/payments/mock")
@Tag(name = "9 - Mock Payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final WalletService walletService;

    @PostMapping("/charge")
    public ResponseEntity<MockPaymentResponseDTO> charge(@Valid @RequestBody MockPaymentRequestDTO body,
                                                         @RequestParam(required = false) String payerEmail) {
        String email = payerEmail != null && !payerEmail.isBlank() ? payerEmail : currentEmailOrNull();
        if (email == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta payerEmail.");
        return ResponseEntity.ok(paymentService.processPayment(email, body));
    }

    @GetMapping("/wallet")
    public WalletDTO myWallet() {
        String email = currentEmail();
        return WalletDTO.from(walletService.getOrCreateWallet(email));
    }

    @PostMapping("/wallet/topup")
    public WalletDTO topUp(@RequestBody Map<String, BigDecimal> body) {
        BigDecimal amount = body.get("amount");
        if (amount == null || amount.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "amount > 0 requerido.");
        }
        return WalletDTO.from(walletService.topUp(currentEmail(), amount));
    }

    private String currentEmail() {
        String e = currentEmailOrNull();
        if (e == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return e;
    }

    private String currentEmailOrNull() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getPrincipal() == null) return null;
        if (auth.getPrincipal() instanceof JwtUserDetails j) return j.username();
        return null;
    }
}