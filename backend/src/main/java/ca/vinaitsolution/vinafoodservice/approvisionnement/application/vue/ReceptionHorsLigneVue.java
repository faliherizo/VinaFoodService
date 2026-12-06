package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Réception en cours téléchargée sur la tablette (VF-15) : commande, numéro, bon de livraison, version lue, articles attendus avec
 * le dernier constat de chacun.
 */
public record ReceptionHorsLigneVue(UUID commandeId, String numero, Bon bon, long version, List<ArticleHorsLigne> articles) {

    /** Numéro du bon de livraison et jour de la livraison. */
    public record Bon(String numero, LocalDate livreLe) {

        public Bon {
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(livreLe, "livreLe");
        }
    }

    /** Denrée commandée, format, quantité commandée (unités de commande) et quantité livrée au dernier constat. */
    public record ArticleHorsLigne(UUID denreeId, String denreeNom, String format, BigDecimal commandee, Optional<BigDecimal> livree) {

        public ArticleHorsLigne {
            Objects.requireNonNull(denreeId, "denreeId");
            Objects.requireNonNull(livree, "livree");
        }
    }

    public ReceptionHorsLigneVue {
        Objects.requireNonNull(commandeId, "commandeId");
        Objects.requireNonNull(bon, "bon");
        articles = List.copyOf(articles);
    }
}
