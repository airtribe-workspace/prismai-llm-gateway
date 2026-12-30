package com.prismai.gateway.repository;

import com.prismai.gateway.domain.CacheEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface CacheEntryRepository extends JpaRepository<CacheEntry, Long> {
    List<CacheEntry> findByVirtualKeyAndModelAlias(String virtualKey, String modelAlias);

    @Transactional
    @Modifying
    @Query("UPDATE CacheEntry e SET e.hitCount = e.hitCount + 1 WHERE e.id = :id")
    void incrementHits(Long id);
}
