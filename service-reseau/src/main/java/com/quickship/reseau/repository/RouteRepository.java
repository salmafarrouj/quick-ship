package com.quickship.reseau.repository;

import com.quickship.reseau.entity.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

    /**
     * V4 : réserve atomiquement une place, seulement s'il en reste.
     * Renvoie le nombre de lignes modifiées : 1 = réservé, 0 = tournée pleine.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Route r SET r.colisReserves = r.colisReserves + 1
            WHERE r.id = :id AND r.colisReserves < r.capaciteColis
            """)
    int reserverPlace(@Param("id") Long id);

    /**
     * V4 : libère atomiquement une place, seulement s'il y en a une réservée.
     * Renvoie 1 = libéré, 0 = aucune réservation à libérer.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Route r SET r.colisReserves = r.colisReserves - 1
            WHERE r.id = :id AND r.colisReserves > 0
            """)
    int libererPlace(@Param("id") Long id);
}