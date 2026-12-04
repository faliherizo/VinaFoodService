package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.List;
import java.util.UUID;

/** Allergène calculé d'une version (ADR 0113), sa présence et les noms des denrées qui l'apportent. */
public record AllergeneRecetteVue(UUID allergeneId, String presence, List<String> denrees) {

    public AllergeneRecetteVue {
        denrees = List.copyOf(denrees);
    }
}
