package ca.vinaitsolution.vinafoodservice.referentiel.application.vue;

import java.util.List;
import java.util.Map;

/** Type de référentiel d'un gabarit, devenu catalogue du tenant, avec ses valeurs initiales dans leur ordre. */
public record CatalogueGabaritVue(String code, Map<String, String> libelles, List<ValeurGabaritVue> valeurs) {

    public CatalogueGabaritVue {
        libelles = Map.copyOf(libelles);
        valeurs = List.copyOf(valeurs);
    }
}
