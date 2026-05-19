package com.example.hw2;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.concurrent.ThreadLocalRandom;

public final class RandomCurrencyRateService implements CurrencyRateService {
    private static final BigDecimal BASE_RATE = new BigDecimal("92.50");

    @Override
    public BigDecimal currentUsdRubRate() {
        double randomDelta = ThreadLocalRandom.current().nextDouble(-1.25, 1.25);
        return BASE_RATE.add(BigDecimal.valueOf(randomDelta)).setScale(2, RoundingMode.HALF_UP);
    }
}
