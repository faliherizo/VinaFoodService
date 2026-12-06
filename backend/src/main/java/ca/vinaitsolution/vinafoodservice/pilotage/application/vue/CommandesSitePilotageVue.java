package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Commandes d'un site : soumises à la validation, et envoyées dont la livraison est encore attendue. */
public record CommandesSitePilotageVue(UUID siteId, long aValider, long envoyees) {

    public CommandesSitePilotageVue {
        Objects.requireNonNull(siteId, "siteId");
    }
}
