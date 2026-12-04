package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SitesConnus;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SitesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

/** Couche anticorruption vers le port publié du module organisation : aucun de ses types ne traverse la frontière. */
@Component
public class SitesPrevisionAdaptateur implements SitesPrevision, SitesConnus {

    private final RepertoireInstallations installations;

    public SitesPrevisionAdaptateur(RepertoireInstallations installations) {
        this.installations = installations;
    }

    @Override
    public boolean estOuvert(LocataireId locataire, SiteId site) {
        return installations.installation(locataire, site.valeur().toString()).map(InstallationVue::estActive).orElse(false);
    }

    @Override
    public boolean existe(LocataireId locataire, SiteId site) {
        return installations.installation(locataire, site.valeur().toString()).isPresent();
    }
}
