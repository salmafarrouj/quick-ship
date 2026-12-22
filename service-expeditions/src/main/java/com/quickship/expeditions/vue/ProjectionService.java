package com.quickship.expeditions.vue;

import com.quickship.contratevent.commun.ColisPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * V8.2 : applique un fait à la vue. Le statut cible vient du TOPIC (pas du payload) ;
 * la garde d'ordre refuse tout statut de rang inférieur ou égal : la vue ne recule jamais,
 * même si les faits arrivent dans le désordre ou sont rejoués.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ProjectionService {

    private final ColisVueRepository colisVueRepository;

    /**
     * @param numeroSuivi identité métier du colis : protège contre un ancien fait portant le même id
     *                    (les id H2 en mémoire repartent à 1 à chaque redémarrage, les topics, eux, gardent tout)
     * @param colis       payload du contrat (peut être null pour les faits V7 du cycle de vie)
     */
    public void appliquer(Long id, String numeroSuivi, String statutCible, ColisPayload colis, String motif, String source) {
        ColisVue vue = colisVueRepository.findById(id).orElse(null);
        if (vue == null || !vue.getNumeroSuivi().equals(numeroSuivi)) {
            log.info("[Projection] {} : aucune vue pour le colis {} ({}) : fait ancien ignoré", source, id, numeroSuivi);
            return;
        }
        int rangCible = ColisVue.RANGS.get(statutCible);
        if (rangCible <= vue.getRang()) {
            log.info("[Projection] {} ignoré pour le colis {} : vue déjà à {} (rang {} >= {})",
                    source, id, vue.getStatut(), vue.getRang(), rangCible);
            return;
        }

        vue.setStatut(statutCible);
        vue.setRang(rangCible);
        if (colis != null) {
            // Le contrat enrichi apporte ce que la vue affiche : plus besoin d'appeler clients ou reseau
            if (colis.nomClient() != null) vue.setNomClient(colis.nomClient());
            if (colis.emailClient() != null) vue.setEmailClient(colis.emailClient());
            if (colis.villeDepart() != null) vue.setVilleDepart(colis.villeDepart());
            if (colis.villeArrivee() != null) vue.setVilleArrivee(colis.villeArrivee());
            if (colis.dateDepart() != null) vue.setDateDepart(colis.dateDepart());
        }
        if (motif != null) {
            vue.setMotif(motif.length() > 300 ? motif.substring(0, 300) : motif);
        }
        vue.setMisAJourLe(LocalDateTime.now());
        colisVueRepository.save(vue);
        log.info("[Projection] {} : colis {} → {} (rang {})", source, id, statutCible, rangCible);
    }

    /** Test 6 : remet toutes les vues à leur état de naissance (la projection les reconstruit ensuite). */
    public int reinitialiser() {
        return colisVueRepository.reinitialiser();
    }
}
