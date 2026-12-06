package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/**
 * Unité du seuil d'un type d'alerte ou d'anomalie : jours, portions, pourcentage ; corrections, heures, dixièmes de score robuste,
 * portions par convive ; sans objet pour un type qui n'a pas de fenêtre.
 */
public enum UniteSeuil {
    JOURS,
    PORTIONS,
    POURCENTAGE,
    CORRECTIONS,
    HEURES,
    DIXIEMES,
    PORTIONS_PAR_CONVIVE,
    SANS_OBJET
}
