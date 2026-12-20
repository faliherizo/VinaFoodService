package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;

import java.util.Objects;
import java.util.Optional;

/**
 * Commande envoyée, sa réception si elle est commencée (EF-39 à EF-41) et, tant qu'elle n'est pas attestée, l'avis de livraison le plus
 * récent du fournisseur, comparé à la commande (VF-53).
 */
public record ReceptionDetailVue(CommandeDetailVue commande, Optional<ReceptionVue> reception, Optional<AvisDetailVue> avis) {

    public ReceptionDetailVue {
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(reception, "reception");
        Objects.requireNonNull(avis, "avis");
    }
}
