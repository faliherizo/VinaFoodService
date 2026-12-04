package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.Map;
import java.util.UUID;

/** Valeur d'un catalogue désigné (type de plat, mode de cuisson, ustensile, unité, allergène) ; seules celles en vigueur se proposent. */
public record ReferenceRecetteVue(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {

    public ReferenceRecetteVue {
        libelles = Map.copyOf(libelles);
    }
}
