package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur;

/**
 * Résultat du rejeu d'une saisie (ADR 0102) : appliquée ; doublon (déjà appliquée sous la même clé, rien n'est réécrit) ; conflit
 * (la donnée du serveur a changé ou ne l'admet plus : la personne choisit) ; refusée (invalide, hors portée ou expirée).
 */
public enum StatutOperation {
    APPLIQUEE,
    DOUBLON,
    CONFLIT,
    REFUSEE
}
