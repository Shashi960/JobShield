package com.jobshield;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * JobShieldApplication — Entry point for the JobShield Spring Boot application.
 *
 * The @SpringBootApplication annotation enables:
 * 1. Auto-configuration based on classpath dependencies.
 * 2. Component scanning in the com.jobshield package.
 * 3. Configuration properties support.
 */
@SpringBootApplication
public class JobShieldApplication {

    public static void main(String[] args) {
        SpringApplication.run(JobShieldApplication.class, args);
    }
}
