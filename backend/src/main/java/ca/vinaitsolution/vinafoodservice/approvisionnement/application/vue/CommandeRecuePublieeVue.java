package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Commande émise telle que publiée (VF-21) : numéro, site, fournisseur, réception (jour de livraison, attestée ou non), lignes, et
 * son annulation après l'envoi (VF-92 : la finance en libère l'engagement).
 * La quantité gardée d'un article n'est donnée qu'une fois la réception attestée ; un article attesté sans constat n'a rien reçu.
 */
public record CommandeRecuePublieeVue(UUID id, String numero, Destination destination, Optional<Livraison> livraison,
                                      List<Article> articles, boolean estAnnulee) {

    /** Site livré et fournisseur. */
    public record Destination(UUID site, UUID fournisseur) {

        public Destination {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(fournisseur, "fournisseur");
        }
    }

    /** Jour de la livraison inscrit au bon et attestation de la réception. */
    public record Livraison(LocalDate livreeLe, boolean estAttestee) {

        public Livraison {
            Objects.requireNonNull(livreeLe, "livreeLe");
        }
    }

    /** Ligne de la commande : denrée et son nom, article retenu (code, format), quantité commandée, prix figé et quantité gardée. */
    public record Article(UUID denree, String nom, Produit produit, BigDecimal commandee, BigDecimal prix, Optional<BigDecimal> gardee) {

        public Article {
            Objects.requireNonNull(denree, "denree");
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(produit, "produit");
            Objects.requireNonNull(commandee, "commandee");
            Objects.requireNonNull(prix, "prix");
            Objects.requireNonNull(gardee, "gardee");
        }
    }

    /** Article du fournisseur : identifiant, code produit et format. */
    public record Produit(UUID article, String code, String format) {

        public Produit {
            Objects.requireNonNull(article, "article");
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(format, "format");
        }
    }

    public CommandeRecuePublieeVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(livraison, "livraison");
        articles = List.copyOf(articles);
    }
}
