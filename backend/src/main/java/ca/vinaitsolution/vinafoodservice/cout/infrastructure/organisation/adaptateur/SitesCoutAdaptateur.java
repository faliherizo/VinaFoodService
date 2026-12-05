package ca.vinaitsolution.vinafoodservice.cout.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.SitesCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import org.springframework.stereotype.Component;

/** Couche anticorruption vers le port publié du module organisation : aucun de ses types ne traverse la frontière. */
@Component
public class SitesCoutAdaptateur implements SitesCout {

    private final RepertoireInstallations installations;

    public SitesCoutAdaptateur(RepertoireInstallations installations) {
        this.installations = installations;
    }

    @Override
    public boolean existe(LocataireId locataire, SiteId site) {
        return installations.installation(locataire, site.valeur().toString()).isPresent();
    }
}
