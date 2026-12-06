package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresFinanceVue;

import java.util.Optional;

/** Paramètres financiers enregistrés du tenant ; vide s'ils ne l'ont jamais été. */
public interface ParametresFinanceLecture {

    Optional<ParametresFinanceVue> parametres(LocataireId locataire);
}
