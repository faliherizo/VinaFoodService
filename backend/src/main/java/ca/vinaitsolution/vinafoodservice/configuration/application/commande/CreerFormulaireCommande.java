package ca.vinaitsolution.vinafoodservice.configuration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.SaisieFormulaireVue;


public record CreerFormulaireCommande(LocataireId locataire, SaisieFormulaireVue saisie, Acteur auteur) {
}
