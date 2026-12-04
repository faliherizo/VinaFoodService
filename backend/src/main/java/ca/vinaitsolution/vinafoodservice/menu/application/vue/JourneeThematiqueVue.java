package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.Map;
import java.util.UUID;

/** Journée thématique du catalogue désigné ; {@code estEnVigueur} : proposée dans les listes de choix. */
public record JourneeThematiqueVue(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {

    public JourneeThematiqueVue {
        libelles = Map.copyOf(libelles);
    }
}
