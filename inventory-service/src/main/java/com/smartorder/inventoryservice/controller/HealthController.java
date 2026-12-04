package com.smartorder.inventoryservice.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Responds 200 OK on root and common health-check paths so container platforms
 * (SnapDeploy, Render, etc.) see a healthy HTTP response on GET and HEAD probes.
 */
@RestController
public class HealthController {

    @RequestMapping(
            value = {"/", "/health", "/healthz", "/api/health", "/actuator/health"},
            method = {RequestMethod.GET, RequestMethod.HEAD}
    )
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "inventory-service");
    }
}
