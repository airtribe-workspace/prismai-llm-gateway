package com.prismai.gateway.repository;
import com.prismai.gateway.domain.RequestLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface RequestLogRepository extends JpaRepository<RequestLog,Long> {
    List<RequestLog> findTop100ByOrderByCreatedAtDesc();
    List<RequestLog> findTop100ByVirtualKeyOrderByCreatedAtDesc(String key);
}
