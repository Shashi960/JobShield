package com.jobshield.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * HealthCheckController — Minimal test controller to verify that Spring Boot
 * is running and can serve HTTP REST requests.
 */
@RestController
@RequestMapping("/api")
public class HealthCheckController {

    /**
     * Responds to GET /api/ping with application status details in JSON format.
     */
    @GetMapping("/ping")
    public Map<String, Object> ping() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("project", "JobShield");
        response.put("framework", "Spring Boot");
        response.put("message", "JobShield backend is running successfully!");
        return response;
    }
}
