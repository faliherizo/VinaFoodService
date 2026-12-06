package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Prestataire affecté à un site au jour de référence d'un rapport (VF-24). */
public record PrestatairePilotageVue(UUID siteId, UUID id, String nom) {

    public PrestatairePilotageVue {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
    }
}
