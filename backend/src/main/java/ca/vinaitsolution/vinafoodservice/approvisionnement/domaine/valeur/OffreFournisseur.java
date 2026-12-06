package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Objects;

/**
 * Offre d'un fournisseur pour une denrée au jour de la livraison : un article actif, son conditionnement et son prix en vigueur par
 * unité de commande (contrat d'approvisionnement, VF-03), strictement positif.
 */
public record OffreFournisseur(ArticleId article, DenreeId denree, Conditionnement conditionnement, BigDecimal prix) {

    public OffreFournisseur {
        Objects.requireNonNull(article, "article");
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(conditionnement, "conditionnement");
        if (prix.signum() <= 0) {
            throw new IllegalArgumentException("Prix non positif");
        }
    }

    /** Prix d'une unité principale de la denrée, non arrondi. */
    public BigDecimal prixUnitaire() {
        return prix.divide(conditionnement.facteur(), MathContext.DECIMAL128);
    }
}
