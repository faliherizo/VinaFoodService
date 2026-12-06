package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Site lisible dans les rapports : identifiant et nom (VF-24). */
public record SitePilotageVue(UUID id, String nom) {

    public SitePilotageVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
    }
}
