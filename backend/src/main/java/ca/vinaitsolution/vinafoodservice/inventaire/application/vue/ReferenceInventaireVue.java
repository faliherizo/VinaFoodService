package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.util.Map;
import java.util.UUID;

/** Valeur d'un catalogue désigné par le tenant (motif, périodicité, unité) et sa vigueur au jour. */
public record ReferenceInventaireVue(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {

    public ReferenceInventaireVue {
        libelles = Map.copyOf(libelles);
    }
}
