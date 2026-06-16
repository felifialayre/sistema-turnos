package ar.uba.fi.ingsoft1.product_example.payment.controller;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import ar.uba.fi.ingsoft1.product_example.shared.exception.*;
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
        if (email == null) throw new InvalidDomainException("Falta payerEmail.");
        return ResponseEntity.ok(paymentService.processPayment(email, body));
    }

    @GetMapping("/wallet")
    public WalletDTO myWallet(@RequestParam(required = false) String payerEmail) {
        return WalletDTO.from(walletService.getOrCreateWallet(resolveEmail(payerEmail)));
    }

    @PostMapping("/wallet/topup")
    public WalletDTO topUp(@RequestBody Map<String, BigDecimal> body,
                           @RequestParam(required = false) String payerEmail) {
        BigDecimal amount = body.get("amount");
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidDomainException("amount > 0 requerido.");
        }
        return WalletDTO.from(walletService.topUp(resolveEmail(payerEmail), amount));
    }

    private String resolveEmail(String payerEmail) {
        String email = payerEmail != null && !payerEmail.isBlank() ? payerEmail : currentEmailOrNull();
        if (email == null) throw new InvalidDomainException("Falta payerEmail.");
        return email;
    }

    private String currentEmailOrNull() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getPrincipal() == null) return null;
        if (auth.getPrincipal() instanceof JwtUserDetails j) return j.username();
        return null;
    }
}