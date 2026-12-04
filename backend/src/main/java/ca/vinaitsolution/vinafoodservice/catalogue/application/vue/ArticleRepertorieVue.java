package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.util.UUID;

/**
 * Article actif d'un fournisseur, publié aux autres modules (VF-03) : l'article, sa denrée, le code produit du fournisseur, le
 * format et la désignation (nom de la denrée).
 */
public record ArticleRepertorieVue(UUID id, UUID denreeId, String codeProduit, String format, String designation) {
}
