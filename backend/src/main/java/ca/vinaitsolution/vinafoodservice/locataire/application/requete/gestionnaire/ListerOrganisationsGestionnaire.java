package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.OrganisationLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerOrganisationsRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OrganisationListeeVue;

import java.util.List;

/** Organisations proposées au choix avant la connexion (MT-12 b) ; une organisation masquée n'y figure jamais. */
public class ListerOrganisationsGestionnaire {

    private final OrganisationLecture lecture;

    public ListerOrganisationsGestionnaire(OrganisationLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<OrganisationListeeVue> traiter(ListerOrganisationsRequete requete) {
        return lecture.visibles();
    }
}
