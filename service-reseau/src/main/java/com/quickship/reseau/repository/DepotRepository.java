package com.quickship.reseau.repository;

import com.quickship.reseau.entity.Depot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Accès aux données des dépôts.
 * JpaRepository fournit déjà : save, findById, findAll, deleteById, existsById...
 */
@Repository
public interface DepotRepository extends JpaRepository<Depot, Long> {

    /** Tous les dépôts d'une ville (sans tenir compte des majuscules). */
    List<Depot> findByVilleIgnoreCase(String ville);
}