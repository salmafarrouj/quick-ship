package com.quickship.clients;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * service-clients : comptes expéditeurs et réclamations.
 */
@SpringBootApplication
@EnableFeignClients
public class ServiceClientsApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServiceClientsApplication.class, args);
    }
}