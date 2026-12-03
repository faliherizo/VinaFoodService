package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.OrganisationLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireOrganisationRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OrganisationVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeLocataire;

import java.util.Optional;

/** Organisation par son code (lien direct) ; un code mal formé est simplement introuvable (MT-12, règle 7). */
public class LireOrganisationGestionnaire {

    private final OrganisationLecture lecture;

    public LireOrganisationGestionnaire(OrganisationLecture lecture) {
        this.lecture = lecture;
    }

    public Optional<OrganisationVue> traiter(LireOrganisationRequete requete) {
        try {
            return lecture.parCode(new CodeLocataire(requete.code()));
        } catch (ValidationEchouee codeMalForme) {
            return Optional.empty();
        }
    }
}
