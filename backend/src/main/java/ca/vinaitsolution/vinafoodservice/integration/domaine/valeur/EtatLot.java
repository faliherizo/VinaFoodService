package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/**
 * État d'un lot de reprise, déduit de ses lignes : validé sans erreur, validé avec des lignes rejetées, rejeté (aucune ligne
 * reprise), appliqué (au moins une ligne reprise ou déjà présente).
 */
public enum EtatLot {
    VALIDE,
    VALIDE_AVEC_ERREURS,
    REJETE,
    APPLIQUE
}
