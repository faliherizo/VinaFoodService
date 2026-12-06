package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Map;
import java.util.UUID;

/** Motif de retour du catalogue désigné, ses libellés par langue et sa vigueur au jour. */
public record MotifRetourVue(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {

    public MotifRetourVue {
        libelles = Map.copyOf(libelles);
    }
}
