package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import java.util.Objects;

/**
 * Article d'un fournisseur tel qu'il a été reconnu (copie du catalogue au moment du chargement ou du prix convenu) : article,
 * denrée, code produit, désignation et format. Le rapport montre ce qui a été chargé, même si la denrée change de nom.
 */
public record ArticleRetenu(ArticleId article, DenreeId denree, String codeProduit, String designation, String format) {

    public ArticleRetenu {
        Objects.requireNonNull(article, "article");
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(codeProduit, "codeProduit");
        Objects.requireNonNull(designation, "designation");
        Objects.requireNonNull(format, "format");
    }
}
