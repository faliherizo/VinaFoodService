package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.IdentitesExternesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerIdentitesExternesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.IdentiteExterneRattacheeVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;

import java.util.List;

/** Identités externes d'un compte du tenant (404 si le compte n'est pas du tenant). */
public class ListerIdentitesExternesGestionnaire {

    private final AccesLecture acces;
    private final IdentitesExternesLecture lecture;

    public ListerIdentitesExternesGestionnaire(AccesLecture acces, IdentitesExternesLecture lecture) {
        this.acces = acces;
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<IdentiteExterneRattacheeVue> traiter(ListerIdentitesExternesRequete requete) {
        acces.utilisateur(requete.locataire(), requete.utilisateur()).orElseThrow(UtilisateurIntrouvable::new);
        return lecture.duCompte(requete.locataire(), requete.utilisateur());
    }
}
