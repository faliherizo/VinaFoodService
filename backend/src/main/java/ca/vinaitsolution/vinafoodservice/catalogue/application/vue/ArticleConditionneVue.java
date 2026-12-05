package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Article actif d'un fournisseur, publié avec son conditionnement (VF-06) : l'article, sa denrée, son fournisseur, son code produit,
 * son format et son facteur (unités principales de la denrée par unité de commande, ADR 0108), qui ramène un prix à l'unité
 * principale.
 */
public record ArticleConditionneVue(UUID id, UUID denreeId, UUID fournisseurId, String codeProduit, String format, BigDecimal facteur) {
}
