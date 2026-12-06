package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Ligne d'une commande (EF-36) : la denrée et son nom au moment de la préparation, l'article retenu chez le fournisseur, les
 * quantités du besoin (unité principale), la quantité proposée (unités de commande, arrondie au supérieur), la quantité commandée
 * et le prix convenu par unité de commande. Une quantité modifiée garde la proposition à côté.
 */
public record LigneCommandeFournisseur(Article article, Besoin.Quantites besoin, BigDecimal proposee, QuantiteCommandee commandee,
                            BigDecimal prix) {

    /** Denrée et article commandés : identifiants, nom de la denrée, unité principale et conditionnement de l'article. */
    public record Article(DenreeId denree, String nom, UniteId unite, ArticleId id, Conditionnement conditionnement) {

        public Article {
            Objects.requireNonNull(denree, "denree");
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(unite, "unite");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(conditionnement, "conditionnement");
        }
    }

    public LigneCommandeFournisseur {
        Objects.requireNonNull(article, "article");
        Objects.requireNonNull(besoin, "besoin");
        Objects.requireNonNull(proposee, "proposee");
        Objects.requireNonNull(commandee, "commandee");
        Objects.requireNonNull(prix, "prix");
    }

    public DenreeId denree() {
        return article.denree();
    }

    public LigneCommandeFournisseur commander(QuantiteCommandee quantite) {
        return new LigneCommandeFournisseur(article, besoin, proposee, quantite, prix);
    }

    /** Quantité commandée × prix convenu, au cent. */
    public BigDecimal montant() {
        return commandee.valeur().multiply(prix).setScale(2, RoundingMode.HALF_UP);
    }
}
