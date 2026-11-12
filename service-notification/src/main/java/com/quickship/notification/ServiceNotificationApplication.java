package com.quickship.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Microservice de notifications : reçoit les événements métier via RabbitMQ
 * et prévient les clients par email.
 */
@SpringBootApplication
@EnableFeignClients
public class ServiceNotificationApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServiceNotificationApplication.class, args);
    }
}