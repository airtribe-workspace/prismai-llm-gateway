package com.prismai.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "prism")
public record PrismProperties(
        String adminToken,
        long providerTimeoutMs,
        String configFile,
        String pricingFile,
        String seedFile
) {}
