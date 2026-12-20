package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Réception en cours téléchargée sur la tablette (VF-15) : commande, numéro, bon de livraison, version lue, articles attendus avec
 * le dernier constat de chacun et ce que l'avis de livraison le plus récent du fournisseur en annonce (VF-55).
 */
public record ReceptionHorsLigneVue(UUID commandeId, String numero, Bon bon, long version, List<ArticleHorsLigne> articles) {

    /** Numéro du bon de livraison et jour de la livraison. */
    public record Bon(String numero, LocalDate livreLe) {

        public Bon {
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(livreLe, "livreLe");
        }
    }

    /**
     * Denrée commandée, format, quantité commandée (unités de commande), quantité livrée au dernier constat et annonce de l'avis de
     * livraison pour cet article (vide sans avis, ou si l'avis ne le nomme pas).
     */
    public record ArticleHorsLigne(UUID denreeId, String denreeNom, String format, BigDecimal commandee, Optional<BigDecimal> livree,
                                   Optional<AnnonceAvis> annonce) {

        public ArticleHorsLigne {
            Objects.requireNonNull(denreeId, "denreeId");
            Objects.requireNonNull(livree, "livree");
            Objects.requireNonNull(annonce, "annonce");
        }
    }

    /**
     * Ce que l'avis de livraison annonce pour un article (VF-53, VF-55), proposé à la saisie hors ligne comme en ligne : numéro de
     * l'avis, type du constat ({@code CONFORME}, {@code QUANTITE}, {@code MANQUANT}, {@code SUBSTITUTION}), quantité annoncée (zéro
     * pour un article manquant), lot et péremption annoncés et, pour une substitution, le code de l'article livré à la place.
     */
    public record AnnonceAvis(String numeroAvis, String type, BigDecimal quantite, Optional<String> lot, Optional<LocalDate> peremption,
                              Optional<String> codeSubstitut) {

        public AnnonceAvis {
            Objects.requireNonNull(numeroAvis, "numeroAvis");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(lot, "lot");
            Objects.requireNonNull(peremption, "peremption");
            Objects.requireNonNull(codeSubstitut, "codeSubstitut");
        }
    }

    public ReceptionHorsLigneVue {
        Objects.requireNonNull(commandeId, "commandeId");
        Objects.requireNonNull(bon, "bon");
        articles = List.copyOf(articles);
    }
}
