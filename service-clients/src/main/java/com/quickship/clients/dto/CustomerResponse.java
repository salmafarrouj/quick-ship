package com.quickship.clients.dto;

import com.quickship.clients.entity.Customer;
import com.quickship.clients.entity.StatutCustomer;

import java.math.BigDecimal;

/**
 * Données renvoyées au client pour un compte expéditeur.
 */
public record CustomerResponse(
        Long id,
        String nom,
        String email,
        BigDecimal encours,
        BigDecimal plafondCredit,
        BigDecimal creditDisponible,
        StatutCustomer statut
) {

    /** Convertit une entité Customer en DTO, en calculant le crédit disponible. */
    public static CustomerResponse fromEntity(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getNom(),
                customer.getEmail(),
                customer.getEncours(),
                customer.getPlafondCredit(),
                customer.getPlafondCredit().subtract(customer.getEncours()),
                customer.getStatut()
        );
    }
}