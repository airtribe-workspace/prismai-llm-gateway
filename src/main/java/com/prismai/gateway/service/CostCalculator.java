package com.prismai.gateway.service;

import com.prismai.gateway.config.GatewayConfig;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class CostCalculator {
    private final GatewayConfig config;
    public CostCalculator(GatewayConfig config){this.config=config;}
    public BigDecimal calculate(String model,int promptTokens,int completionTokens){
        GatewayConfig.Price price=config.price(model);
        if(price==null) throw new IllegalArgumentException("No pricing configured for model: "+model);
        BigDecimal input=price.inputPerMillion().multiply(BigDecimal.valueOf(promptTokens));
        BigDecimal output=price.outputPerMillion().multiply(BigDecimal.valueOf(completionTokens));
        return input.add(output).divide(BigDecimal.valueOf(1_000_000),10,RoundingMode.HALF_UP);
    }
}
