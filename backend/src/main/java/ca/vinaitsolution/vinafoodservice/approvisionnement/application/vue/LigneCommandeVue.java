package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * Ligne d'une commande telle que lue : denrée (nom figé à la préparation, unité principale), article (code, format, facteur), quantités
 * du besoin en unité principale, quantités proposée et commandée en unités de commande, prix convenu et montant.
 */
public record LigneCommandeVue(Denree denree, Article article, Besoin besoin, Commandee commandee) {

    /** Denrée commandée. */
    public record Denree(UUID id, String nom, UUID uniteId) {
    }

    /** Article retenu chez le fournisseur. */
    public record Article(UUID id, String codeProduit, String format, BigDecimal facteur) {
    }

    /** Besoin des menus, stock, en attente et besoin net (unité principale). */
    public record Besoin(BigDecimal menus, BigDecimal stock, BigDecimal enAttente, BigDecimal net) {
    }

    /** Quantité proposée et commandée (unités de commande), prix par unité de commande et montant de la ligne. */
    public record Commandee(BigDecimal proposee, BigDecimal quantite, BigDecimal prix, BigDecimal montant) {
    }

    public LigneCommandeVue {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(article, "article");
        Objects.requireNonNull(besoin, "besoin");
        Objects.requireNonNull(commandee, "commandee");
    }
}
