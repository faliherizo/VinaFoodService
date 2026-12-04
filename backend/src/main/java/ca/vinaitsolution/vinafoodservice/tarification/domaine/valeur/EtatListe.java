package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

/**
 * État d'une liste de prix, déduit de ses lignes : {@code REJETEE} (au moins une ligne en erreur, aucun prix appliqué),
 * {@code EN_EXAMEN} (au moins une ligne en quarantaine), {@code APPLIQUEE} sinon.
 */
public enum EtatListe {
    APPLIQUEE,
    EN_EXAMEN,
    REJETEE
}
