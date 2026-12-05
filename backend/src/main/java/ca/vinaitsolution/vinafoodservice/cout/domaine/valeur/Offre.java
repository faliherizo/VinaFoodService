package ca.vinaitsolution.vinafoodservice.cout.domaine.valeur;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Objects;

/**
 * Offre d'une denrée au site (EF-10) : un article actif d'un fournisseur qui dessert le site, son code et son format, son prix en
 * vigueur par unité de commande et son facteur (unités principales de la denrée par unité de commande, ADR 0108).
 */
public record Offre(ArticleId article, FournisseurId fournisseur, Conditionnement conditionnement, BigDecimal prix) {

    /** Code produit, format et facteur de l'article ; le facteur est strictement positif. */
    public record Conditionnement(String codeProduit, String format, BigDecimal facteur) {

        public Conditionnement {
            Objects.requireNonNull(codeProduit, "codeProduit");
            Objects.requireNonNull(format, "format");
            if (facteur.signum() <= 0) {
                throw new IllegalArgumentException("Facteur de conditionnement non positif");
            }
        }
    }

    public Offre {
        Objects.requireNonNull(article, "article");
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(conditionnement, "conditionnement");
        if (prix.signum() <= 0) {
            throw new IllegalArgumentException("Prix non positif");
        }
    }

    /** Coût d'une unité principale de la denrée, non arrondi (34 chiffres significatifs). */
    public BigDecimal coutUnitaire() {
        return prix.divide(conditionnement.facteur(), MathContext.DECIMAL128);
    }
}
