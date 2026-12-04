package ca.vinaitsolution.vinafoodservice.organisation.application.vue;

import java.util.Map;
import java.util.UUID;

/** Type de site ou de lieu de stockage proposé par un catalogue du tenant ; seuls ceux en vigueur s'attribuent. */
public record TypeStructureVue(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {

    public TypeStructureVue {
        libelles = Map.copyOf(libelles);
    }
}
