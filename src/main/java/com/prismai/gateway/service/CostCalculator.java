package com.prismai.gateway.service;

import com.prismai.gateway.config.GatewayCatalog;
import com.prismai.gateway.config.ModelPrice;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class CostCalculator {
    private static final BigDecimal TOKENS_PER_PRICE_UNIT = BigDecimal.valueOf(1_000_000);
    private static final int COST_SCALE = 10;

    private final GatewayCatalog catalog;

    public CostCalculator(GatewayCatalog catalog) {
        this.catalog = catalog;
    }

    public BigDecimal calculate(String model, int promptTokens, int completionTokens) {
        ModelPrice price = catalog.priceOf(model);
        BigDecimal input = price.inputPerMillion().multiply(BigDecimal.valueOf(promptTokens));
        BigDecimal output = price.outputPerMillion().multiply(BigDecimal.valueOf(completionTokens));
        return input.add(output).divide(TOKENS_PER_PRICE_UNIT, COST_SCALE, RoundingMode.HALF_UP);
    }
}
