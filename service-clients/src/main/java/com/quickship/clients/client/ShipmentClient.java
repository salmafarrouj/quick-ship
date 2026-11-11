package com.quickship.clients.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Appels REST vers service-expeditions, trouvé par son nom dans Eureka.
 */
@FeignClient(name = "service-expeditions", path = "/api/shipments")
public interface ShipmentClient {

    @GetMapping("/{id}")
    ShipmentDto findById(@PathVariable("id") Long id);
}