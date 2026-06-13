package ar.uba.fi.ingsoft1.product_example.payment.strategy;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

import ar.uba.fi.ingsoft1.product_example.shared.exception.InvalidDomainException;

@Component
@RequiredArgsConstructor
public class PaymentStrategyFactory {

    private final List<PaymentStrategy> strategies;

    public PaymentStrategy getStrategy(String methodCode) {
        return findStrategy(methodCode)
                .orElseThrow(() -> new InvalidDomainException("Método de pago no soportado."));
    }

    public Optional<PaymentStrategy> findStrategy(String methodCode) {
        return strategies.stream()
                .filter(strategy -> strategy.supports(methodCode))
                .findFirst();
    }
}