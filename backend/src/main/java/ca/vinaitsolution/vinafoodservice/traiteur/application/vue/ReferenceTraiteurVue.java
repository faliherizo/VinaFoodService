package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.util.Map;
import java.util.UUID;

/** Valeur d'un référentiel du tenant : identifiant, code, libellés par langue, en vigueur aujourd'hui ou retirée. */
public record ReferenceTraiteurVue(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {

    public ReferenceTraiteurVue {
        libelles = Map.copyOf(libelles);
    }
}
