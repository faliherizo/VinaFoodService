package ca.vinaitsolution.vinafoodservice.menu.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesConsultables;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SiteConsultableVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.util.List;

/** Couche anticorruption vers le port publié des sites du module organisation (VF-42) : aucun de ses types ne traverse la frontière. */
@Component
public class SitesConsultablesAdaptateur implements SitesConsultables {

    private final RepertoireInstallations installations;

    public SitesConsultablesAdaptateur(RepertoireInstallations installations) {
        this.installations = installations;
    }

    @Override
    @ReferentielBorne
    public List<SiteConsultableVue> sites(LocataireId locataire) {
        return installations.installations(locataire).stream().map(SitesConsultablesAdaptateur::site).toList();
    }

    private static SiteConsultableVue site(InstallationVue installation) {
        return new SiteConsultableVue(installation.id(), installation.nom(), ZoneId.of(installation.implantation().fuseau()),
                installation.estActive());
    }
}
