package com.example.hw2;

import java.math.BigDecimal;
import java.time.Instant;

public interface CurrencyRateService {
    BigDecimal currentUsdRubRate();

    default Instant timestamp() {
        return Instant.now();
    }
}
