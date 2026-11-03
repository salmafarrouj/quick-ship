package com.quickship.clients.repository;

import com.quickship.clients.entity.Customer;
import com.quickship.clients.entity.StatutCustomer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Accès aux données des comptes expéditeurs.
 */
@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    /** Comptes ayant un statut donné. */
    List<Customer> findByStatut(StatutCustomer statut);

    /** Un compte existe-t-il déjà avec cet email ? (création) */
    boolean existsByEmailIgnoreCase(String email);

    /** Un AUTRE compte que celui-ci utilise-t-il déjà cet email ? (modification) */
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}