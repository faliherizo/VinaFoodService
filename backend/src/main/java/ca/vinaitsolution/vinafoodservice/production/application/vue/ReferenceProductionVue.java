package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.util.Map;
import java.util.UUID;

/** Valeur d'un référentiel du tenant : identifiant, code, libellés par langue, en vigueur aujourd'hui ou retirée. */
public record ReferenceProductionVue(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {

    public ReferenceProductionVue {
        libelles = Map.copyOf(libelles);
    }
}
