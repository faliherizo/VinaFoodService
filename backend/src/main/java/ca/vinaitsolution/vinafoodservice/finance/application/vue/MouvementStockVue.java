package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Jambe écrite au journal de l'inventaire pour une denrée : quantité, coût unitaire retenu, valeur positive (ADR 0124). */
public record MouvementStockVue(UUID denreeId, BigDecimal quantite, BigDecimal coutUnitaire, BigDecimal valeur) {
}
