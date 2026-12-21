package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Mouvement d'inventaire écrit par une jambe de transfert : quantité, coût unitaire et valeur figés ; pour une sortie, les lots sortis
 * et leur part (VF-58, ADR 0185).
 */
public record MouvementStockVue(UUID denreeId, BigDecimal quantite, BigDecimal coutUnitaire, BigDecimal valeur, List<LotStockVue> lots) {

    public MouvementStockVue {
        lots = List.copyOf(lots);
    }

    /** Mouvement sans lot. */
    public MouvementStockVue(UUID denreeId, BigDecimal quantite, BigDecimal coutUnitaire, BigDecimal valeur) {
        this(denreeId, quantite, coutUnitaire, valeur, List.of());
    }
}
