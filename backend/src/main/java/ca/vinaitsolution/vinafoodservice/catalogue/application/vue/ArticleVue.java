package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Article d'un fournisseur : code produit, format, unité de commande et nombre d'unités principales par unité de commande. */
public record ArticleVue(UUID id, UUID fournisseurId, String codeProduit, String format, UUID uniteCommandeId, BigDecimal facteur,
                         boolean estActif) {
}
