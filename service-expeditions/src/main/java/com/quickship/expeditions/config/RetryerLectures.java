package com.quickship.expeditions.config;

import feign.Request;
import feign.RetryableException;
import feign.Retryer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Retry Feign : réessaie une erreur passagère (connexion refusée, coupure réseau),
 * uniquement pour les lectures (GET).
 * Une écriture (POST /reservations) n'est jamais rejouée : si la première tentative
 * avait réussi côté serveur, on réserverait deux places.
 */
public class RetryerLectures implements Retryer {

    private static final Logger log = LoggerFactory.getLogger(RetryerLectures.class);
    private static final int TENTATIVES_MAX = 3;
    private static final long ATTENTE_MS = 500;

    private int tentative = 1;

    @Override
    public void continueOrPropagate(RetryableException e) {
        if (e.method() != Request.HttpMethod.GET || tentative >= TENTATIVES_MAX) {
            throw e;   // écriture, ou plus de tentative : on abandonne
        }
        log.warn("Retry {}/{} après erreur passagère : {}", tentative + 1, TENTATIVES_MAX, e.getMessage());
        try {
            Thread.sleep(ATTENTE_MS * tentative);   // 500 ms, puis 1 s
        } catch (InterruptedException interruption) {
            Thread.currentThread().interrupt();
            throw e;
        }
        tentative++;
    }

    /** Feign crée une copie neuve pour chaque requête (compteur remis à 1). */
    @Override
    public Retryer clone() {
        return new RetryerLectures();
    }
}