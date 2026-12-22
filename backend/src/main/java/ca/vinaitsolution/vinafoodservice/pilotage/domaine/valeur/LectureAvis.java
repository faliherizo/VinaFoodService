package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/**
 * Issue du marquage d'un avis comme lu (VF-50, VF-77) : seul le passage de non lu à lu ({@link #LU}) change le compteur de la
 * personne ; un avis déjà lu ne change rien ; un avis inconnu, d'une autre personne ou d'un autre tenant est introuvable.
 */
public enum LectureAvis {
    LU,
    DEJA_LU,
    INTROUVABLE
}
