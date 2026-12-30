package com.prismai.gateway.config;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record ModelPrice(
        @JsonProperty("input_per_1m") BigDecimal inputPerMillion,
        @JsonProperty("output_per_1m") BigDecimal outputPerMillion) {}
