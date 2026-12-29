package com.prismai.gateway.repository;
import com.prismai.gateway.domain.CacheEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CacheEntryRepository extends JpaRepository<CacheEntry,Long> {
    List<CacheEntry> findByVirtualKeyAndModelAlias(String key,String alias);
    long countByVirtualKey(String key);
}
