package com.prismai.gateway;

import com.prismai.gateway.config.GatewayConfig;
import com.prismai.gateway.service.CostCalculator;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class CostCalculatorTest {
    @Test void costUsesProviderPriceAndReportedTokens(){
        GatewayConfig config=new GatewayConfig(null,null){
            @Override public Price price(String model){return new Price(new BigDecimal("0.15"),new BigDecimal("0.60"));}
        };
        BigDecimal cost=new CostCalculator(config).calculate("alpha-small",1000,1000);
        assertEquals(new BigDecimal("0.0007500000"),cost);
    }
}
