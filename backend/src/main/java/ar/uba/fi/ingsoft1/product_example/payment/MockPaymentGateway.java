package ar.uba.fi.ingsoft1.product_example.payment;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.payment.dto.MockPaymentRequestDTO;
import ar.uba.fi.ingsoft1.product_example.payment.dto.MockPaymentResponseDTO;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MockPaymentGateway {

    private final WalletRepository walletRepository;
    private final PaymentTransactionRepository txRepository;

    @Transactional
    public MockPaymentResponseDTO charge(String payerEmail, MockPaymentRequestDTO req) {
        Wallet wallet = walletRepository.findByEmail(payerEmail)
                .orElseGet(() -> walletRepository.save(new Wallet(payerEmail, BigDecimal.ZERO)));

        PaymentTransaction tx = new PaymentTransaction();
        tx.setPayerEmail(payerEmail);
        tx.setAmount(req.amount());
        tx.setSimulatedCard(req.cardCode());
        tx.setAppointmentId(req.appointmentId());

        String code = req.cardCode() == null || req.cardCode().isBlank() ? "WALLET" : req.cardCode().toUpperCase();
        String message;

        switch (code) {
            case "APRO" -> {
                tx.setStatus("APPROVED");
                message = "Pago aprobado (tarjeta de prueba APRO).";
            }
            case "OTHE" -> {
                tx.setStatus("REJECTED_OTHER");
                message = "Pago rechazado por el emisor (tarjeta de prueba OTHE).";
            }
            case "FUND" -> {
                tx.setStatus("REJECTED_INSUFFICIENT_FUNDS");
                message = "Pago rechazado: fondos insuficientes (tarjeta de prueba FUND).";
            }
            case "WALLET" -> {
                if (wallet.getBalance().compareTo(req.amount()) < 0) {
                    tx.setStatus("REJECTED_INSUFFICIENT_FUNDS");
                    message = "Fondos insuficientes.";
                } else {
                    wallet.setBalance(wallet.getBalance().subtract(req.amount()));
                    walletRepository.save(wallet);
                    tx.setStatus("APPROVED");
                    message = "Pago aprobado con saldo de billetera.";
                }
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "cardCode inválido. Usá: APRO, OTHE, FUND o WALLET.");
        }

        txRepository.save(tx);
        return MockPaymentResponseDTO.from(tx, wallet.getBalance(), message);
    }

    @Transactional
    public Wallet getOrCreateWallet(String email) {
        return walletRepository.findByEmail(email)
                .orElseGet(() -> walletRepository.save(new Wallet(email, BigDecimal.ZERO)));
    }

    @Transactional
    public Wallet topUp(String email, BigDecimal amount) {
        Wallet w = getOrCreateWallet(email);
        w.setBalance(w.getBalance().add(amount));
        return walletRepository.save(w);
    }
}
