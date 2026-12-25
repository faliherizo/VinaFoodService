package ca.vinaitsolution.vinafoodservice.menu.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Couche anticorruption vers le port publié du module organisation : aucun de ses types ne traverse la frontière. */
@Component
public class SitesMenuAdaptateur implements SitesMenu {

    private final RepertoireInstallations installations;

    public SitesMenuAdaptateur(RepertoireInstallations installations) {
        this.installations = installations;
    }

    @Override
    public boolean estOuvert(LocataireId locataire, SiteId site) {
        return installations.installation(locataire, site.valeur().toString()).map(InstallationVue::estActive).orElse(false);
    }

    @Override
    public Optional<TypeSiteId> typeSite(LocataireId locataire, SiteId site) {
        return installations.installation(locataire, site.valeur().toString()).flatMap(InstallationVue::typeId).map(TypeSiteId::new);
    }
}
