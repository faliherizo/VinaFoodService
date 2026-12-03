package ca.vinaitsolution.vinafoodservice.referentiel.application.vue;

/** Résultat de la vérification d'une valeur pour un type actif : validité et forme normalisée à protéger. */
public record IdentifiantVerifieVue(TypeIdentifiantVue type, boolean estValide, String valeurNormalisee) {
}
