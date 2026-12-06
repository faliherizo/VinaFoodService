package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Denrée du catalogue vue du pilotage (niveaux critiques) : nom et unité principale. */
public record DenreePilotageVue(UUID id, String nom, UUID unitePrincipaleId) {

    public DenreePilotageVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(unitePrincipaleId, "unitePrincipaleId");
    }
}
