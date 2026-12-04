package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import java.util.Objects;

/**
 * Conditionnement d'un article : format de vente du fournisseur, unité de commande, et nombre d'unités principales de la denrée
 * dans une unité de commande (ADR 0103) ; deux fournisseurs vendent souvent la même denrée en caisses de tailles différentes.
 */
public record Conditionnement(FormatArticle format, UniteId uniteCommande, FacteurConversion facteur) {

    public Conditionnement {
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(uniteCommande, "uniteCommande");
        Objects.requireNonNull(facteur, "facteur");
    }
}
