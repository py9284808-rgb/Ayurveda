package com.ayurvedacare.repository;

import com.ayurvedacare.model.AiUsageLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AiUsageLogRepository extends JpaRepository<AiUsageLog, Long> {
    List<AiUsageLog> findByBusinessIdOrderByCreatedAtDesc(Long businessId);
    long countByBusinessIdAndCreatedAtAfter(Long businessId, LocalDateTime after);
}
