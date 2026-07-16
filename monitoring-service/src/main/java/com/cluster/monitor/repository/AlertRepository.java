package com.cluster.monitor.repository;

import com.cluster.monitor.model.Alert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findByResolved(Boolean resolved);
    List<Alert> findByNodeIdAndResolved(Long nodeId, Boolean resolved);
    Optional<Alert> findFirstByNodeIdAndTypeAndResolvedOrderByCreatedAtDesc(Long nodeId, String type, Boolean resolved);
}
