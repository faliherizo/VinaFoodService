package ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresLecture;
import ca.vinaitsolution.vinafoodservice.production.application.requete.ListerSurplusRequete;
import ca.vinaitsolution.vinafoodservice.production.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusVue;

/** Surplus disponibles d'un site un jour donné (EF-45), par date limite croissante. */
public class ListerSurplusGestionnaire {

    private final RegistresLecture registres;
    private final SiteLisible site;

    public ListerSurplusGestionnaire(RegistresLecture registres, SiteLisible site) {
        this.registres = registres;
        this.site = site;
    }

    public Page<SurplusVue> traiter(ListerSurplusRequete requete) {
        site.verifier(requete.locataire(), requete.site());
        return registres.surplus(requete.locataire(), requete.site(), requete.jour(), requete.pagination());
    }
}
