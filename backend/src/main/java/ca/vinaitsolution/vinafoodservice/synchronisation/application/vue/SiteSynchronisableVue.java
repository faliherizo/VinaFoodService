package ca.vinaitsolution.vinafoodservice.synchronisation.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Site actif que la personne peut synchroniser. */
public record SiteSynchronisableVue(UUID id, String nom) {

    public SiteSynchronisableVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
    }
}
