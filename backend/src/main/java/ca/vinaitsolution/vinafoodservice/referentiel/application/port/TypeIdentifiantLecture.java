package ca.vinaitsolution.vinafoodservice.referentiel.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.TypeIdentifiantVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.TypeIdentifiantId;

import java.util.List;
import java.util.Optional;

/** Projection des types d'identifiant du tenant. */
public interface TypeIdentifiantLecture {

    @ReferentielBorne
    List<TypeIdentifiantVue> lister(LocataireId locataire, boolean actifsSeulement);

    Optional<TypeIdentifiantVue> parCode(LocataireId locataire, String code);

    Optional<TypeIdentifiantVue> parIdentifiant(LocataireId locataire, TypeIdentifiantId id);
}
