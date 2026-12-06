package ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.ListerSitesSynchronisationRequete;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.SiteSynchronisableVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.PermissionSynchronisation;

import java.util.List;

/** Sites actifs du tenant dans la portée de la synchronisation, par code (référentiel borné à 200 sites). */
public class ListerSitesSynchronisationGestionnaire {

    private final RepertoireInstallations installations;
    private final PorteeUtilisateur portee;

    public ListerSitesSynchronisationGestionnaire(RepertoireInstallations installations, PorteeUtilisateur portee) {
        this.installations = installations;
        this.portee = portee;
    }

    @ReferentielBorne
    public List<SiteSynchronisableVue> traiter(ListerSitesSynchronisationRequete requete) {
        return installations.installations(requete.locataire()).stream().filter(site -> site.estActive())
                .filter(site -> portee.autorise(PermissionSynchronisation.SYNCHRONISER.code(), site.id().toString()))
                .map(site -> new SiteSynchronisableVue(site.id(), site.nom())).toList();
    }
}
