package com.cluster.monitor.repository;

import com.cluster.monitor.model.HealthRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface HealthRecordRepository extends JpaRepository<HealthRecord, Long> {
    List<HealthRecord> findByNodeIdOrderByTimestampDesc(Long nodeId);
    
    @Query("SELECT h FROM HealthRecord h WHERE h.nodeId = :nodeId ORDER BY h.timestamp DESC LIMIT :limit")
    List<HealthRecord> findRecentByNodeId(Long nodeId, int limit);

    @Query("SELECT AVG(h.latency) FROM HealthRecord h WHERE h.nodeId = :nodeId AND h.status != 'UNKNOWN'")
    Double getAverageLatencyByNodeId(Long nodeId);

    @Query("SELECT AVG(h.latency) FROM HealthRecord h WHERE h.status != 'UNKNOWN'")
    Double getAverageLatencyAllNodes();

    long countByStatus(com.cluster.monitor.model.NodeStatus status);

    @Query("SELECT COUNT(h) FROM HealthRecord h WHERE h.status = 'DOWN'")
    long countFailedRequests();

    List<HealthRecord> findByTimestampAfter(Instant timestamp);

    long countByNodeId(Long nodeId);

    @Query("SELECT COUNT(h) FROM HealthRecord h WHERE h.nodeId = :nodeId AND (h.status = 'UP' OR h.status = 'WARNING')")
    long countHealthyRecordsByNodeId(Long nodeId);
}
