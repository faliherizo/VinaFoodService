package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import org.springframework.stereotype.Component;

import java.util.List;

/** Sites du tenant, publiés par l'organisation (fermés compris : un rapport porte aussi sur le passé). */
@Component
public class SitesPilotageAdaptateur implements SitesPilotage {

    private final RepertoireInstallations installations;

    public SitesPilotageAdaptateur(RepertoireInstallations installations) {
        this.installations = installations;
    }

    @Override
    @ReferentielBorne
    public List<SitePilotageVue> sites(LocataireId locataire) {
        return installations.installations(locataire).stream().map(site -> new SitePilotageVue(site.id(), site.nom())).toList();
    }
}
