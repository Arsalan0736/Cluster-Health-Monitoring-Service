package com.cluster.monitor.repository;

import com.cluster.monitor.model.Node;
import com.cluster.monitor.model.NodeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NodeRepository extends JpaRepository<Node, Long> {
    Optional<Node> findByUrl(String url);
    List<Node> findByStatus(NodeStatus status);
    List<Node> findByServiceGroup(String serviceGroup);
    List<Node> findByMaintenanceMode(Boolean maintenanceMode);
    List<Node> findByStatusAndServiceGroup(NodeStatus status, String serviceGroup);
}
