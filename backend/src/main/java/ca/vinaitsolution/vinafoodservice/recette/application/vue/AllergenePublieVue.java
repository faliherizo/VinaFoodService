package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Allergène calculé d'une recette tel que le bottin le publie (VF-42) : valeur du catalogue, libellés par langue et présence. */
public record AllergenePublieVue(UUID allergeneId, Map<String, String> libelles, String presence) {

    public AllergenePublieVue {
        Objects.requireNonNull(allergeneId, "allergeneId");
        libelles = Map.copyOf(libelles);
        Objects.requireNonNull(presence, "presence");
    }
}
