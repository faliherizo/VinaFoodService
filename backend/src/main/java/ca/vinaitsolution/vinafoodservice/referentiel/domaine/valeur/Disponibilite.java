package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

/**
 * Disponibilité d'une valeur pour les nouvelles saisies (MT-04 bis) : une valeur suspendue n'est plus proposée, mais les données
 * qui la référencent restent intactes. État courant, non daté et réversible, distinct du retrait (définitif et daté).
 */
public enum Disponibilite {
    PROPOSEE,
    SUSPENDUE
}
