package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Commande envoyée dont la réception demande l'avis de livraison (VF-53) : son identifiant dans le tenant. */
public record CommandeAviseeVue(UUID commandeId) {

    public CommandeAviseeVue {
        Objects.requireNonNull(commandeId, "commandeId");
    }
}
