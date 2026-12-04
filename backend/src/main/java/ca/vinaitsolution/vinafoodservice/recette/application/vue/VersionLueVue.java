package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;

/** Version telle qu'enregistrée : son résumé et son contenu (valeurs du domaine, déjà validées). */
public record VersionLueVue(VersionResumeVue resume, ContenuVersion contenu) {
}
