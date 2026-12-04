package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

/**
 * Statut d'une ligne de liste de prix (invariant du domaine : il décide si un prix s'applique). {@code APPLIQUEE} et
 * {@code ACCEPTEE} ont ajouté leur prix ; {@code EN_QUARANTAINE} attend l'examen ; {@code REJETEE} et {@code EN_ERREUR} n'en
 * ajoutent aucun.
 */
public enum StatutLigne {
    APPLIQUEE,
    EN_QUARANTAINE,
    ACCEPTEE,
    REJETEE,
    EN_ERREUR;

    public boolean ajouteSonPrix() {
        return this == APPLIQUEE || this == ACCEPTEE;
    }
}
