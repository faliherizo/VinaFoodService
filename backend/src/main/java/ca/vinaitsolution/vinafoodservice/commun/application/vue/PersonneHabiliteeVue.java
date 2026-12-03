package ca.vinaitsolution.vinafoodservice.commun.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Compte actif habilité (VM-09) : identifiant du compte, sujet (à ne jamais rendre par l'API) et nom affiché. */
public record PersonneHabiliteeVue(UUID id, String sujet, String nomAffiche) {

    public PersonneHabiliteeVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(nomAffiche, "nomAffiche");
    }
}
