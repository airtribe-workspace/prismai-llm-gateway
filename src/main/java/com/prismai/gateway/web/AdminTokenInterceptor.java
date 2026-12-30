package com.prismai.gateway.web;

import com.prismai.gateway.config.PrismProperties;
import com.prismai.gateway.exception.PrismException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class AdminTokenInterceptor implements HandlerInterceptor {
    public static final String HEADER = "X-Prism-Admin-Token";

    private final byte[] adminToken;

    public AdminTokenInterceptor(PrismProperties properties) {
        this.adminToken = properties.adminToken().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String supplied = request.getHeader(HEADER);
        if (supplied == null || !MessageDigest.isEqual(adminToken, supplied.getBytes(StandardCharsets.UTF_8))) {
            throw new PrismException(HttpStatus.UNAUTHORIZED, "authentication_error", "Missing or invalid " + HEADER);
        }
        return true;
    }
}
