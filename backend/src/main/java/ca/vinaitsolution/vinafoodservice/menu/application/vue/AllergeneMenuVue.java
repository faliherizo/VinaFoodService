package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Allergène d'un mets vu du menu (VF-42) : valeur du catalogue du tenant, libellés par langue, présence (CONTIENT ou TRACES). */
public record AllergeneMenuVue(UUID id, Map<String, String> libelles, String presence) {

    public AllergeneMenuVue {
        Objects.requireNonNull(id, "id");
        libelles = Map.copyOf(libelles);
        Objects.requireNonNull(presence, "presence");
    }
}
