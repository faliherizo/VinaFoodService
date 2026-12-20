package ca.vinaitsolution.vinafoodservice.traiteur.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ImputationTraiteurVue;

import java.util.Optional;

/** Projection des paramètres d'imputation des services de traiteur ; vide s'ils n'ont jamais été enregistrés (ADR 0176). */
public interface ImputationTraiteurLecture {

    Optional<ImputationTraiteurVue> imputation(LocataireId locataire);
}
