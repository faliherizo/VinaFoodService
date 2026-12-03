package ca.vinaitsolution.vinafoodservice.organisation.application.vue;

import java.util.Map;
import java.util.UUID;

/** Catalogue du tenant proposé comme catalogue des types d'installation. */
public record CatalogueDisponibleVue(UUID id, String code, Map<String, String> libelles) {

    public CatalogueDisponibleVue {
        libelles = Map.copyOf(libelles);
    }
}
