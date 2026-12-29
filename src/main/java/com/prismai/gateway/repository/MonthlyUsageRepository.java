package com.prismai.gateway.repository;
import com.prismai.gateway.domain.MonthlyUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface MonthlyUsageRepository extends JpaRepository<MonthlyUsage,Long> {
    Optional<MonthlyUsage> findByVirtualKeyAndMonthKey(String key,String month);
}
