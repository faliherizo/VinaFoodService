package ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerRegionsRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.RegionVue;

import java.util.List;

/** Régions du tenant, par code (VF-01a, CA-1). */
public class ListerRegionsGestionnaire {

    private final InstallationLecture lecture;

    public ListerRegionsGestionnaire(InstallationLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<RegionVue> traiter(ListerRegionsRequete requete) {
        return lecture.regions(requete.locataire());
    }
}
