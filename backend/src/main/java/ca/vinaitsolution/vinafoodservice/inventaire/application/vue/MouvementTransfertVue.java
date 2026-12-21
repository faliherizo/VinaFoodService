package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Jambe écrite d'un transfert pour une denrée : quantité (positive, unité principale), coût unitaire retenu et valeur (positive, 4
 * décimales) telle que le journal l'a figée (ADR 0124) ; pour une sortie, les lots consommés et leur part (VF-58, ADR 0185).
 */
public record MouvementTransfertVue(UUID denreeId, BigDecimal quantite, BigDecimal coutUnitaire, BigDecimal valeur,
                                    List<LotTransfertVue> lots) {

    public MouvementTransfertVue {
        lots = List.copyOf(lots);
    }
}
