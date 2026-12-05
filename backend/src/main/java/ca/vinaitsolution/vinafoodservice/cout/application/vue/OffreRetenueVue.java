package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/**
 * Offre qui chiffre une ligne (ADR 0104) : fournisseur et son nom (vide s'il est inconnu), article, code produit, format, prix par unité de commande et coût
 * par unité principale de la denrée (4 décimales).
 */
public record OffreRetenueVue(UUID fournisseurId, Optional<String> fournisseur, UUID articleId, String codeProduit, String format, BigDecimal prix,
                              BigDecimal coutUnitaire) {
}
