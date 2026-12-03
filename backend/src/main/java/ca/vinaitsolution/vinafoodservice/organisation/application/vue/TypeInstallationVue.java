package ca.vinaitsolution.vinafoodservice.organisation.application.vue;

import java.util.Map;
import java.util.UUID;

/** Type d'installation proposé par le catalogue du tenant ; seuls ceux en vigueur s'attribuent à une nouvelle installation. */
public record TypeInstallationVue(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {

    public TypeInstallationVue {
        libelles = Map.copyOf(libelles);
    }
}
