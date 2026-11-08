package com.quickship.clients.controller;

import com.quickship.clients.dto.CustomerRequest;
import com.quickship.clients.dto.CustomerResponse;
import com.quickship.clients.dto.MontantRequest;
import com.quickship.clients.entity.StatutCustomer;
import com.quickship.clients.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * API REST des comptes expéditeurs.
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    /** GET /api/customers (option : ?statut=ACTIF ou SUSPENDU) */
    @GetMapping
    public List<CustomerResponse> findAll(@RequestParam(required = false) StatutCustomer statut) {
        return customerService.findAll(statut);
    }

    /** GET /api/customers/{id} */
    @GetMapping("/{id}")
    public CustomerResponse findById(@PathVariable Long id) {
        return customerService.findById(id);
    }

    /** POST /api/customers → 201 Created */
    @PostMapping
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerRequest request) {
        CustomerResponse created = customerService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    /** PUT /api/customers/{id} */
    @PutMapping("/{id}")
    public CustomerResponse update(@PathVariable Long id,
                                   @Valid @RequestBody CustomerRequest request) {
        return customerService.update(id, request);
    }

    /** DELETE /api/customers/{id} → 204 No Content */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        customerService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** V4 : POST /api/customers/{id}/verifications → 200 si le compte peut payer, 409 sinon */
    @PostMapping("/{id}/verifications")
    public CustomerResponse verifierCredit(@PathVariable Long id,
                                           @Valid @RequestBody MontantRequest request) {
        return customerService.verifierCredit(id, request.montant());
    }

    /** V4 : POST /api/customers/{id}/encours → ajoute le montant d'un transport livré */
    @PostMapping("/{id}/encours")
    public CustomerResponse augmenterEncours(@PathVariable Long id,
                                             @Valid @RequestBody MontantRequest request) {
        return customerService.augmenterEncours(id, request.montant());
    }

    /** V4 : POST /api/customers/{id}/reglements → enregistre un paiement du client */
    @PostMapping("/{id}/reglements")
    public CustomerResponse enregistrerReglement(@PathVariable Long id,
                                                 @Valid @RequestBody MontantRequest request) {
        return customerService.enregistrerReglement(id, request.montant());
    }
}