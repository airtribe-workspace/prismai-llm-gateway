package com.prismai.gateway.service;
import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.repository.TenantKeyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
@Service
public class AuthenticationService {
    private final TenantKeyRepository repository;
    public AuthenticationService(TenantKeyRepository repository){this.repository=repository;}
    public TenantKey authenticate(String authorization){
        if(authorization==null || !authorization.startsWith("Bearer "))
            throw new PrismException(HttpStatus.UNAUTHORIZED,"authentication_error","A valid Bearer virtual key is required");
        String key=authorization.substring(7).trim();
        return repository.findByVirtualKeyAndActiveTrue(key)
                .orElseThrow(()->new PrismException(HttpStatus.UNAUTHORIZED,"authentication_error","Invalid or disabled virtual key"));
    }
}
