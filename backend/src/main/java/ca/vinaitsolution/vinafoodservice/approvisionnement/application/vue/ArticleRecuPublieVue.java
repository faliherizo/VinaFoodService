package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Article d'une commande dont la réception est attestée (VF-39) : la commande (identifiant, numéro, jour de livraison), la denrée,
 * les quantités commandée et livrée (en unités de commande), et les prix — convenu à la commande, reçu s'il diffère (prix de la
 * substitution) — avec la présence d'une substitution.
 */
public record ArticleRecuPublieVue(Commande commande, Denree denree, Quantites quantites, Prix prix) {

    /** Commande : identifiant, numéro, jour de livraison inscrit au bon. */
    public record Commande(UUID id, String numero, LocalDate livreeLe) {

        public Commande {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(livreeLe, "livreeLe");
        }
    }

    /** Denrée commandée et son nom figé à la commande. */
    public record Denree(UUID id, String nom) {

        public Denree {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(nom, "nom");
        }
    }

    /** Quantités commandée et livrée (somme des constats). */
    public record Quantites(BigDecimal commandee, BigDecimal livree) {

        public Quantites {
            Objects.requireNonNull(commandee, "commandee");
            Objects.requireNonNull(livree, "livree");
        }
    }

    /** Prix convenu, prix reçu (substitution à un autre prix) et présence d'une substitution. */
    public record Prix(BigDecimal convenu, Optional<BigDecimal> recu, boolean estSubstitue) {

        public Prix {
            Objects.requireNonNull(convenu, "convenu");
            Objects.requireNonNull(recu, "recu");
        }
    }

    public ArticleRecuPublieVue {
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(quantites, "quantites");
        Objects.requireNonNull(prix, "prix");
    }
}
