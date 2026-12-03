package ca.vinaitsolution.vinafoodservice.referentiel.application.vue;

import java.util.Map;
import java.util.UUID;

/** Catalogue lu, avec sa version courante (étiquette {@code ETag}, EF-03). */
public record CatalogueVue(UUID id, String code, Map<String, String> libelles, long version) {

    public CatalogueVue {
        libelles = Map.copyOf(libelles);
    }
}
