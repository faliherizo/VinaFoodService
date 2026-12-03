package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.IdentiteExterneRattacheeVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.List;

public interface IdentitesExternesLecture {

    @ReferentielBorne
    List<IdentiteExterneRattacheeVue> duCompte(LocataireId locataire, UtilisateurId utilisateur);
}
