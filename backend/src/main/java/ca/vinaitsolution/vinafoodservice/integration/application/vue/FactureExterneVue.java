package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Facture fournisseur lue dans le système comptable (VF-27, I8), telle que reçue : référence du document, fournisseur comptable, numéro
 * et date de la facture, numéro de la commande réglée, devise et articles (code comptable, quantité, prix unitaire).
 */
public record FactureExterneVue(String reference, String fournisseur, PieceFactureExterne piece, List<ArticleFactureExterne> articles) {

    /** Numéro et date de la facture, commande réglée et devise. */
    public record PieceFactureExterne(String numero, LocalDate date, String commande, String devise) {
    }

    /** Article facturé : code comptable, quantité et prix unitaire. */
    public record ArticleFactureExterne(String article, BigDecimal quantite, BigDecimal prix) {
    }

    public FactureExterneVue {
        articles = articles == null ? List.of() : List.copyOf(articles);
    }
}
