package com.prismai.gateway.repository;

import com.prismai.gateway.domain.TenantKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TenantKeyRepository extends JpaRepository<TenantKey, Long> {
    Optional<TenantKey> findByVirtualKeyAndActiveTrue(String virtualKey);

    boolean existsByVirtualKey(String virtualKey);
}
