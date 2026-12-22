package com.quickship.expeditions.vue;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/** V8.2 : accès à la table colis_vue (modèle de lecture). */
public interface ColisVueRepository extends JpaRepository<ColisVue, Long> {

    Optional<ColisVue> findByNumeroSuivi(String numeroSuivi);

    List<ColisVue> findByCustomerIdOrderByIdDesc(Long customerId);

    /** Reconstruction (test 6) : chaque vue revient à son état de naissance, la projection rejoue ensuite les faits. */
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE ColisVue v SET v.statut = 'EN_ATTENTE_CLIENT', v.rang = 0, v.motif = NULL,
                   v.nomClient = NULL, v.emailClient = NULL, v.villeDepart = NULL, v.villeArrivee = NULL, v.dateDepart = NULL
            """)
    int reinitialiser();
}
