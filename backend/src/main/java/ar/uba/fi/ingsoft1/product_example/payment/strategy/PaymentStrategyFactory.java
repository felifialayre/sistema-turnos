package ar.uba.fi.ingsoft1.product_example.payment.strategy;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PaymentStrategyFactory {

    private final List<PaymentStrategy> strategies;

    public PaymentStrategy getStrategy(String methodCode) {
        return strategies.stream()
                .filter(strategy -> strategy.supports(methodCode))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, 
                        "cardCode inválido. Usá: APRO, OTHE, FUND o WALLET."
                ));
    }
}