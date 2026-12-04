package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.util.Map;
import java.util.UUID;

/** Type de repas, de travaux ou d'événement : valeur d'un catalogue désigné par le tenant, libellée par langue. */
public record TypePrevisionVue(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {

    public TypePrevisionVue {
        libelles = Map.copyOf(libelles);
    }
}
