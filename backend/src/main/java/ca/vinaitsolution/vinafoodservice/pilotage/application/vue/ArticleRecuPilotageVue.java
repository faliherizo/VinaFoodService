package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Article reçu d'une commande (EF-63, VF-39) : commande (identifiant, numéro, jour de livraison), denrée (identifiant, nom), quantités
 * commandée et livrée, prix convenu, prix reçu s'il diffère et présence d'une substitution.
 */
public record ArticleRecuPilotageVue(Commande commande, UUID denreeId, String nomDenree, Quantites quantites, Prix prix) {

    /** Commande reçue. */
    public record Commande(UUID id, String numero, LocalDate livreeLe) {

        public Commande {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(livreeLe, "livreeLe");
        }
    }

    /** Quantités commandée et livrée. */
    public record Quantites(BigDecimal commandee, BigDecimal livree) {

        public Quantites {
            Objects.requireNonNull(commandee, "commandee");
            Objects.requireNonNull(livree, "livree");
        }
    }

    /** Prix convenu, prix reçu et substitution. */
    public record Prix(BigDecimal convenu, Optional<BigDecimal> recu, boolean estSubstitue) {

        public Prix {
            Objects.requireNonNull(convenu, "convenu");
            Objects.requireNonNull(recu, "recu");
        }
    }

    public ArticleRecuPilotageVue {
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(denreeId, "denreeId");
        Objects.requireNonNull(nomDenree, "nomDenree");
        Objects.requireNonNull(quantites, "quantites");
        Objects.requireNonNull(prix, "prix");
    }

    /** Clé de l'article : « commande|denrée ». */
    public String cle() {
        return commande.id() + "|" + denreeId;
    }
}
