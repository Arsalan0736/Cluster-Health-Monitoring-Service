package com.cluster.monitor.exception;

public class NodeNotFoundException extends RuntimeException {
    public NodeNotFoundException(String message) {
        super(message);
    }
    
    public NodeNotFoundException(Long id) {
        super("Node not found with ID: " + id);
    }
}
