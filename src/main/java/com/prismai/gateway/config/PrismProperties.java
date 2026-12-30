package com.prismai.gateway.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "prism")
public record PrismProperties(
        @NotBlank String adminToken,
        @Min(1) @DefaultValue("5000") long providerTimeoutMs,
        @NotBlank String configFile,
        @NotBlank String pricingFile,
        @NotBlank String seedFile,
        @DefaultValue("true") boolean seedEnabled) {}
