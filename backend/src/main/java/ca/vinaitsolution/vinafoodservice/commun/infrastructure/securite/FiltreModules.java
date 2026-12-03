package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Retire des permissions résolues celles des modules désactivés pour le tenant (MT-10 a, ADR 0019) : leurs routes tombent sous le
 * refus par défaut et leurs menus disparaissent. Sans module désactivé, les permissions passent inchangées.
 */
@Component
public class FiltreModules {

    private final CatalogueModules catalogue;
    private final ModulesInactifs modules;

    public FiltreModules(CatalogueModules catalogue, ModulesInactifs modules) {
        this.catalogue = catalogue;
        this.modules = modules;
    }

    public PermissionsEffectivesVue restreindre(LocataireId locataire, PermissionsEffectivesVue effectives) {
        Set<String> inactifs = modules.modulesInactifs(locataire);
        if (inactifs.isEmpty()) {
            return effectives;
        }
        return effectives.sans(permission -> catalogue.moduleDe(permission).map(inactifs::contains).orElse(false));
    }
}
