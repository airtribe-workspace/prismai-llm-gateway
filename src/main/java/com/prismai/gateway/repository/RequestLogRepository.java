package com.prismai.gateway.repository;

import com.prismai.gateway.domain.RequestLog;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RequestLogRepository extends JpaRepository<RequestLog, Long> {
    List<RequestLog> findAllByOrderByCreatedAtDesc(Limit limit);

    List<RequestLog> findByVirtualKeyOrderByCreatedAtDesc(String virtualKey, Limit limit);
}
