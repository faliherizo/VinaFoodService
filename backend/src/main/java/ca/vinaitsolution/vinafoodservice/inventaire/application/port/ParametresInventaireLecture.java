package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ParametresInventaireVue;

import java.util.Optional;

/** Lecture des paramètres de l'inventaire du tenant (CQRS) ; vide s'ils n'ont jamais été enregistrés. */
public interface ParametresInventaireLecture {

    Optional<ParametresInventaireVue> parametres(LocataireId locataire);
}
