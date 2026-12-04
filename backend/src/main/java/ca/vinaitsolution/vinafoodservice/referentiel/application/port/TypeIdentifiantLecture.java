package ca.vinaitsolution.vinafoodservice.referentiel.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.TypeIdentifiantVue;

import java.util.List;

/** Projection des types d'identifiant du tenant. */
public interface TypeIdentifiantLecture {

    @ReferentielBorne
    List<TypeIdentifiantVue> lister(LocataireId locataire, boolean actifsSeulement);
}
