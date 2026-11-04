package com.quickship.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway de Quick-Ship : point d'entrée unique (port 8080).
 * Les routes sont créées automatiquement à partir des services inscrits dans Eureka.
 */
@SpringBootApplication
public class GatewayServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayServiceApplication.class, args);
    }
}