package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Jambe écrite d'un transfert pour une denrée : quantité (positive, unité principale), coût unitaire retenu et valeur (positive, 4
 * décimales) telle que le journal l'a figée (ADR 0124).
 */
public record MouvementTransfertVue(UUID denreeId, BigDecimal quantite, BigDecimal coutUnitaire, BigDecimal valeur) {
}
