package ca.vinaitsolution.vinafoodservice.production.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.SitesProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

/** Couche anticorruption vers le port publié des sites du module organisation : aucun de ses types ne traverse la frontière. */
@Component
public class SitesProductionAdaptateur implements SitesProduction {

    private final RepertoireInstallations installations;

    public SitesProductionAdaptateur(RepertoireInstallations installations) {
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
