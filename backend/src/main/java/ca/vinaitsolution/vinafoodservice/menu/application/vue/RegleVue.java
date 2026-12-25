package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Règle de composition du tenant : stratégie, paramètres, sévérité, activation, version (ADR 0040) et portée (type de site, VF-90 ;
 * absente : tous les sites).
 */
public record RegleVue(UUID id, String strategie, ParametresRegle parametres, Severite severite, boolean estActive, long version,
                       Optional<UUID> typeSiteId) {

    public RegleVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(strategie, "strategie");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(severite, "severite");
        Objects.requireNonNull(typeSiteId, "typeSiteId");
    }
}
