package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.util.Map;
import java.util.UUID;

/** Valeur d'un catalogue désigné (catégorie, unité, allergène) ; seules celles en vigueur se proposent à la saisie. */
public record ReferenceVue(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {

    public ReferenceVue {
        libelles = Map.copyOf(libelles);
    }
}
