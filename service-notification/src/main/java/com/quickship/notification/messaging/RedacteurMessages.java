package com.quickship.notification.messaging;

import com.quickship.contratevent.colis.ColisAnnuleEvent;
import com.quickship.contratevent.colis.ColisConfirmeEvent;
import com.quickship.contratevent.commun.ColisPayload;
import org.springframework.stereotype.Component;

/**
 * Rédige le sujet et le texte de la notification à partir d'un événement.
 */
@Component
public class RedacteurMessages {

    /** Sujet + corps d'une notification. */
    public record Contenu(String sujet, String corps) { }

    private static final String SIGNATURE = "\n\nL'équipe Quick-Ship";

    public Contenu pour(EvenementColis e) {
        String num = e.numeroSuivi();
        return switch (e.type()) {
            case "CREE" -> new Contenu(
                    "Quick-Ship – Colis " + num + " enregistré",
                    "Bonjour,\n\nVotre colis " + num + " destiné à " + e.destinataireNom()
                            + " a bien été enregistré (" + e.detail() + ").\n"
                            + "Montant du transport : " + e.montantTransport() + " MAD." + SIGNATURE);
            case "DEPART" -> new Contenu(
                    "Quick-Ship – Colis " + num + " en route",
                    "Bonjour,\n\nVotre colis " + num + " a quitté le dépôt et est en route vers "
                            + e.destinataireNom() + "." + SIGNATURE);
            case "LIVRE" -> new Contenu(
                    "Quick-Ship – Colis " + num + " livré",
                    "Bonjour,\n\nVotre colis " + num + " a été livré. " + e.detail() + ".\n"
                            + "Le montant de " + e.montantTransport() + " MAD a été ajouté à votre encours." + SIGNATURE);
            case "RETOUR" -> new Contenu(
                    "Quick-Ship – Colis " + num + " retourné",
                    "Bonjour,\n\nVotre colis " + num + " n'a pas pu être livré et vous est retourné.\n"
                            + "Motif : " + e.detail() + ".\n"
                            + "Une réclamation a été ouverte automatiquement." + SIGNATURE);
            case "PERTE" -> new Contenu(
                    "Quick-Ship – Colis " + num + " déclaré perdu",
                    "Bonjour,\n\nNous sommes désolés : votre colis " + num + " a été déclaré perdu.\n"
                            + "Motif : " + e.detail() + ".\n"
                            + "Une réclamation a été ouverte automatiquement." + SIGNATURE);
            default -> new Contenu(
                    "Quick-Ship – Colis " + num,
                    "Bonjour,\n\nLe statut de votre colis " + num + " est maintenant : " + e.statut() + "." + SIGNATURE);
        };
    }

    /** V8 : colis confirmé (la saga a réussi) : remplace l'ancien e-mail « colis enregistré ». */
    public Contenu pour(ColisConfirmeEvent e) {
        ColisPayload c = e.colis();
        return new Contenu(
                "Quick-Ship – Colis " + c.numeroSuivi() + " confirmé",
                "Bonjour,\n\nVotre colis " + c.numeroSuivi() + " destiné à " + c.destinataireNom()
                        + " est confirmé sur la tournée " + c.villeDepart() + " → " + c.villeArrivee()
                        + " du " + c.dateDepart() + ".\n"
                        + "Montant du transport : " + c.montantTransport() + " MAD." + SIGNATURE);
    }

    /** V8 : colis annulé (refus du compte, de la tournée, ou annulation par le client). */
    public Contenu pour(ColisAnnuleEvent e) {
        ColisPayload c = e.colis();
        return new Contenu(
                "Quick-Ship – Colis " + c.numeroSuivi() + " annulé",
                "Bonjour,\n\nVotre demande d'envoi du colis " + c.numeroSuivi() + " destiné à "
                        + c.destinataireNom() + " a été annulée.\n"
                        + "Motif : " + e.motif() + "." + SIGNATURE);
    }

    public Contenu pour(EvenementReclamation e) {

        String ref = "n° " + e.claimId() + " (colis " + e.shipmentId() + ")";
        return switch (e.type()) {
            case "OUVERTE" -> new Contenu(
                    "Quick-Ship – Réclamation " + e.claimId() + " ouverte",
                    "Bonjour,\n\nVotre réclamation " + ref + " a été ouverte pour un montant de "
                            + e.montant() + " MAD.\nNous vous tiendrons informé de notre décision." + SIGNATURE);
            case "ACCEPTEE" -> new Contenu(
                    "Quick-Ship – Réclamation " + e.claimId() + " acceptée",
                    "Bonjour,\n\nBonne nouvelle : votre réclamation " + ref + " a été acceptée.\n"
                            + "Vous serez remboursé de " + e.montant() + " MAD." + SIGNATURE);
            case "REJETEE" -> new Contenu(
                    "Quick-Ship – Réclamation " + e.claimId() + " rejetée",
                    "Bonjour,\n\nAprès examen, votre réclamation " + ref + " a été rejetée.\n"
                            + "Pour toute question, contactez notre service client." + SIGNATURE);
            default -> new Contenu(
                    "Quick-Ship – Réclamation " + e.claimId(),
                    "Bonjour,\n\nVotre réclamation " + ref + " est maintenant : " + e.statut() + "." + SIGNATURE);
        };
    }
}