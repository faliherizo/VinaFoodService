package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.SitesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SiteVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Sites vus de l'approvisionnement : le site du tenant publié par l'organisation, actif ou non. */
@Component
public class SitesApprovisionnementAdaptateur implements SitesApprovisionnement {

    private final RepertoireInstallations installations;

    public SitesApprovisionnementAdaptateur(RepertoireInstallations installations) {
        this.installations = installations;
    }

    @Override
    public Optional<SiteVue> site(LocataireId locataire, SiteId site) {
        return installations.installation(locataire, site.valeur().toString()).map(trouve -> new SiteVue(trouve.id(), trouve.nom()));
    }
}
