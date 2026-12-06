package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FraicheurComptableFinanceVue;

/** Couche anticorruption vers le connecteur financier (module integration, VF-27) : fraîcheur des données comptables du tenant. */
public interface FraicheurComptableFinance {

    FraicheurComptableFinanceVue fraicheur(LocataireId locataire);
}
