package com.quickship.notification.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client Feign vers service-clients : trouver le nom et l'email du destinataire de la notification.
 */
@FeignClient(name = "service-clients", path = "/api/customers")
public interface CustomerClient {

    @GetMapping("/{id}")
    CustomerDto findById(@PathVariable("id") Long id);
}