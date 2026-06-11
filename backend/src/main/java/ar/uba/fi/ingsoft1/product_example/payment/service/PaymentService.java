package ar.uba.fi.ingsoft1.product_example.payment.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ar.uba.fi.ingsoft1.product_example.payment.MockCardCode;
import ar.uba.fi.ingsoft1.product_example.payment.dto.MockPaymentRequestDTO;
import ar.uba.fi.ingsoft1.product_example.payment.dto.MockPaymentResponseDTO;
import ar.uba.fi.ingsoft1.product_example.payment.dto.PaymentResult;
import ar.uba.fi.ingsoft1.product_example.payment.entity.PaymentTransaction;
import ar.uba.fi.ingsoft1.product_example.payment.entity.Wallet;
import ar.uba.fi.ingsoft1.product_example.payment.repository.PaymentTransactionRepository;
import ar.uba.fi.ingsoft1.product_example.payment.strategy.PaymentStrategy;
import ar.uba.fi.ingsoft1.product_example.payment.strategy.PaymentStrategyFactory;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final WalletService walletService;
    private final PaymentTransactionRepository txRepository;
    private final PaymentStrategyFactory strategyFactory;

    @Transactional
    public MockPaymentResponseDTO processPayment(String payerEmail, MockPaymentRequestDTO req) {
        Wallet wallet = walletService.getOrCreateWallet(payerEmail);

        String methodCode = (req.cardCode() == null || req.cardCode().isBlank()) ? MockCardCode.WALLET.name() : req.cardCode().toUpperCase();

        PaymentStrategy strategy = strategyFactory.getStrategy(methodCode);

        PaymentResult result = strategy.process(req.amount(), wallet, methodCode);

        PaymentTransaction tx = new PaymentTransaction();
        tx.setPayerEmail(payerEmail);
        tx.setAmount(req.amount());
        tx.setSimulatedCard(methodCode);
        tx.setAppointmentId(req.appointmentId());
        tx.setStatus(result.status());

        walletService.save(wallet);
        txRepository.save(tx);

        return MockPaymentResponseDTO.from(tx, wallet.getBalance(), result.message());
    }
}