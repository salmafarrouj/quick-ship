package com.quickship.clients.service;

import com.quickship.clients.dto.CustomerRequest;
import com.quickship.clients.dto.CustomerResponse;
import com.quickship.clients.entity.Customer;
import com.quickship.clients.entity.StatutCustomer;
import com.quickship.clients.exception.BusinessException;
import com.quickship.clients.exception.ResourceNotFoundException;
import com.quickship.clients.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Logique métier des comptes expéditeurs.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CustomerService {

    private final CustomerRepository customerRepository;

    /** Liste tous les comptes, ou seulement ceux d'un statut donné. */
    @Transactional(readOnly = true)
    public List<CustomerResponse> findAll(StatutCustomer statut) {
        List<Customer> customers = (statut == null)
                ? customerRepository.findAll()
                : customerRepository.findByStatut(statut);

        return customers.stream()
                .map(CustomerResponse::fromEntity)
                .toList();
    }

    /** Renvoie un compte par son id, ou une erreur 404. */
    @Transactional(readOnly = true)
    public CustomerResponse findById(Long id) {
        return CustomerResponse.fromEntity(getCustomerOrThrow(id));
    }

    /** Crée un compte : encours à 0, statut ACTIF par défaut. */
    public CustomerResponse create(CustomerRequest request) {
        String email = normaliserEmail(request.email());

        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("Un compte existe déjà avec l'email " + email);
        }

        Customer customer = Customer.builder()
                .nom(request.nom().trim())
                .email(email)
                .encours(BigDecimal.ZERO)
                .plafondCredit(request.plafondCredit())
                .statut(request.statut() != null ? request.statut() : StatutCustomer.ACTIF)
                .build();

        return CustomerResponse.fromEntity(customerRepository.save(customer));
    }

    /** Modifie un compte (l'encours n'est jamais modifié ici). */
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = getCustomerOrThrow(id);
        String email = normaliserEmail(request.email());

        if (customerRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new BusinessException("Un autre compte utilise déjà l'email " + email);
        }

        if (request.plafondCredit().compareTo(customer.getEncours()) < 0) {
            throw new BusinessException("Le plafond de crédit (" + request.plafondCredit()
                    + ") ne peut pas être inférieur à l'encours actuel (" + customer.getEncours() + ")");
        }

        customer.setNom(request.nom().trim());
        customer.setEmail(email);
        customer.setPlafondCredit(request.plafondCredit());
        if (request.statut() != null) {
            customer.setStatut(request.statut());
        }

        return CustomerResponse.fromEntity(customerRepository.save(customer));
    }

    /** Supprime un compte, seulement s'il n'a aucun encours. */
    public void delete(Long id) {
        Customer customer = getCustomerOrThrow(id);

        if (customer.getEncours().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException("Impossible de supprimer un compte avec un encours de "
                    + customer.getEncours());
        }

        customerRepository.delete(customer);
    }

    /**
     * V4 : vérifie qu'un compte peut accepter une nouvelle expédition d'un montant donné.
     * Appelé par service-expeditions avant d'accepter un colis.
     */
    @Transactional(readOnly = true)
    public CustomerResponse verifierCredit(Long id, BigDecimal montant) {
        Customer customer = getCustomerOrThrow(id);

        if (customer.getStatut() != StatutCustomer.ACTIF) {
            throw new BusinessException("Le compte expéditeur " + id + " est "
                    + customer.getStatut() + " : aucune nouvelle expédition n'est acceptée");
        }

        BigDecimal creditDisponible = customer.getPlafondCredit().subtract(customer.getEncours());
        if (montant.compareTo(creditDisponible) > 0) {
            throw new BusinessException("Crédit insuffisant pour le compte " + id
                    + " : montant demandé " + montant + ", crédit disponible " + creditDisponible);
        }

        return CustomerResponse.fromEntity(customer);
    }

    /**
     * V4 : augmente l'encours du montant d'un transport livré.
     * Appelé par service-expeditions quand un colis passe au statut LIVRE.
     */
    public CustomerResponse augmenterEncours(Long id, BigDecimal montant) {
        Customer customer = getCustomerOrThrow(id);
        customer.setEncours(customer.getEncours().add(montant));
        return CustomerResponse.fromEntity(customerRepository.save(customer));
    }

    /** V4 : enregistre un règlement du client, qui diminue son encours. */
    public CustomerResponse enregistrerReglement(Long id, BigDecimal montant) {
        Customer customer = getCustomerOrThrow(id);

        if (montant.compareTo(customer.getEncours()) > 0) {
            throw new BusinessException("Le règlement (" + montant
                    + ") dépasse l'encours actuel (" + customer.getEncours() + ")");
        }

        customer.setEncours(customer.getEncours().subtract(montant));
        return CustomerResponse.fromEntity(customerRepository.save(customer));
    }

    private Customer getCustomerOrThrow(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Compte expéditeur introuvable avec l'id " + id));
    }

    /** Emails stockés en minuscules, sans espaces autour. */
    private String normaliserEmail(String email) {
        return email.trim().toLowerCase();
    }
}