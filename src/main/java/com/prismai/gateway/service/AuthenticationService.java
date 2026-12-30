package com.prismai.gateway.service;

import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.exception.PrismException;
import com.prismai.gateway.repository.TenantKeyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {
    private static final String BEARER_PREFIX = "Bearer ";

    private final TenantKeyRepository tenants;

    public AuthenticationService(TenantKeyRepository tenants) {
        this.tenants = tenants;
    }

    public TenantKey authenticate(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            throw unauthorized("A valid Bearer virtual key is required");
        }
        return tenants.findByVirtualKeyAndActiveTrue(authorization.substring(BEARER_PREFIX.length()).trim())
                .orElseThrow(() -> unauthorized("Invalid or disabled virtual key"));
    }

    private PrismException unauthorized(String message) {
        return new PrismException(HttpStatus.UNAUTHORIZED, "authentication_error", message);
    }
}
