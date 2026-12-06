package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Commande envoyée telle que la facturation la lit : numéro, site, fournisseur, livraison (jour, attestation) et articles — denrée,
 * nom, article retenu, quantité commandée, prix de la commande, quantité gardée une fois la réception attestée.
 */
public record CommandeFactureeVue(UUID id, String numero, UUID siteId, UUID fournisseurId, Optional<Livraison> livraison,
                                  List<Article> articles) {

    /** Jour de la livraison et réception attestée ou non. */
    public record Livraison(LocalDate livreeLe, boolean estAttestee) {
    }

    /** Ligne de la commande. */
    public record Article(UUID denreeId, String designation, Produit produit, BigDecimal quantiteCommandee, BigDecimal prixCommande,
                          Optional<BigDecimal> quantiteRecue) {
    }

    /** Article du fournisseur : identifiant, code et format. */
    public record Produit(UUID articleId, String codeProduit, String format) {
    }

    public CommandeFactureeVue {
        Objects.requireNonNull(livraison, "livraison");
        articles = List.copyOf(articles);
    }

    public boolean estAttestee() {
        return livraison.filter(Livraison::estAttestee).isPresent();
    }
}
