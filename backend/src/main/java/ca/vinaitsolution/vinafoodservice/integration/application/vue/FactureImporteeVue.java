package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Facture du système comptable remise à la finance (port publié {@code CibleComptable}, VF-27), fournisseur et articles traduits :
 * fournisseur, numéro, date, commande réglée, devise et articles (denrée, quantité, prix unitaire).
 */
public record FactureImporteeVue(UUID fournisseur, PieceFactureImportee piece, List<ArticleFactureImporte> articles) {

    /** Numéro et date de la facture, numéro de la commande réglée, devise. */
    public record PieceFactureImportee(String numero, LocalDate date, String commande, String devise) {
    }

    /** Denrée facturée, quantité et prix unitaire. */
    public record ArticleFactureImporte(UUID denree, BigDecimal quantite, BigDecimal prix) {
    }

    public FactureImporteeVue {
        articles = List.copyOf(articles);
    }
}
