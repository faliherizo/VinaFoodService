package ca.vinaitsolution.vinafoodservice.referentiel.application.vue;

import java.util.Map;

/** Valeur initiale d'un type de référentiel. */
public record ValeurGabaritVue(String code, Map<String, String> libelles) {

    public ValeurGabaritVue {
        libelles = Map.copyOf(libelles);
    }
}
