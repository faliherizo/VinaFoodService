package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.JalonsVersion;

/** Version d'une recette dans son historique : numéro, état et instants. */
public record VersionResumeVue(int numero, EtatVersion etat, JalonsVersion jalons) {
}
