package com.prismai.gateway.service;

import com.prismai.gateway.config.GatewayCatalog;
import com.prismai.gateway.config.ModelPrice;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CostCalculatorTest {
    @Test
    void appliesModelPriceToReportedTokens() {
        GatewayCatalog catalog = mock(GatewayCatalog.class);
        when(catalog.priceOf("alpha-small")).thenReturn(new ModelPrice(new BigDecimal("0.15"), new BigDecimal("0.60")));

        assertEquals(new BigDecimal("0.0007500000"), new CostCalculator(catalog).calculate("alpha-small", 1000, 1000));
    }
}
