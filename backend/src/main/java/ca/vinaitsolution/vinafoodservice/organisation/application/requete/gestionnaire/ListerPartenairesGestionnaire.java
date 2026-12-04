package ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerPartenairesRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;

import java.util.List;

/** Organisations partenaires du tenant, triées par code (VF-01b, CA-1). */
public class ListerPartenairesGestionnaire {

    private final PartenaireLecture lecture;

    public ListerPartenairesGestionnaire(PartenaireLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<PartenaireVue> traiter(ListerPartenairesRequete requete) {
        return lecture.partenaires(requete.locataire());
    }
}
