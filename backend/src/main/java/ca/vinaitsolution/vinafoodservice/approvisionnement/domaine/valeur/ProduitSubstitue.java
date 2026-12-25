package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Objects;

/**
 * Article d'une autre denrée livré à la place de l'article commandé (VF-91, EF-41), figé au constat : la denrée, son nom et son unité
 * principale, l'article du fournisseur, son conditionnement et son prix convenu par unité de commande au jour de la livraison.
 */
public record ProduitSubstitue(DenreeId denree, String nom, UniteId unite, ArticleId article, Conditionnement conditionnement,
                               BigDecimal prixConvenu) {

    public ProduitSubstitue {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(unite, "unite");
        Objects.requireNonNull(article, "article");
        Objects.requireNonNull(conditionnement, "conditionnement");
        if (prixConvenu.signum() <= 0) {
            throw new IllegalArgumentException("Prix convenu non positif");
        }
    }

    /** Produit d'une offre du fournisseur pour une denrée nommée. */
    public static ProduitSubstitue de(OffreFournisseur offre, String nom, UniteId unite) {
        return new ProduitSubstitue(offre.denree(), nom, unite, offre.article(), offre.conditionnement(), offre.prix());
    }

    public BigDecimal facteur() {
        return conditionnement.facteur();
    }

    /** Description par défaut : « nom — format ». */
    public String description() {
        return nom + " — " + conditionnement.format();
    }

    /** Prix d'une unité principale, à partir d'un prix par unité de commande. */
    public BigDecimal unitaire(BigDecimal prix) {
        return prix.divide(facteur(), MathContext.DECIMAL64);
    }
}
