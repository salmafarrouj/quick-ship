package com.quickship.reseau.repository;

import com.quickship.reseau.entity.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Accès aux données des tournées.
 */
@Repository
public interface RouteRepository extends JpaRepository<Route, Long> {

    /**
     * Recherche multi-critères : chaque filtre est optionnel (null = ignoré).
     * Résultat trié par date de départ.
     */
    @Query("""
            SELECT r FROM Route r
            WHERE (:villeDepart IS NULL OR LOWER(r.villeDepart) = LOWER(:villeDepart))
              AND (:villeArrivee IS NULL OR LOWER(r.villeArrivee) = LOWER(:villeArrivee))
              AND (:dateDepart IS NULL OR r.dateDepart = :dateDepart)
            ORDER BY r.dateDepart ASC
            """)
    List<Route> search(@Param("villeDepart") String villeDepart,
                       @Param("villeArrivee") String villeArrivee,
                       @Param("dateDepart") LocalDate dateDepart);
}