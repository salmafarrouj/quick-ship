package com.quickship.expeditions.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calcule le montant d'un transport : tarif de base + poids × tarif au kilo.
 * Les tarifs viennent du Config Server (config-repo/service-expeditions.properties).
 */
@Component
public class TarifCalculator {

    private final BigDecimal tarifBase;
    private final BigDecimal tarifParKg;

    public TarifCalculator(@Value("${quickship.tarif.base}") BigDecimal tarifBase,
                           @Value("${quickship.tarif.par-kg}") BigDecimal tarifParKg) {
        this.tarifBase = tarifBase;
        this.tarifParKg = tarifParKg;
    }

    /** Ex : 3 kg → 20.00 + 3 × 5.00 = 35.00 */
    public BigDecimal calculer(double poidsKg) {
        return tarifBase
                .add(tarifParKg.multiply(BigDecimal.valueOf(poidsKg)))
                .setScale(2, RoundingMode.HALF_UP);
    }
}