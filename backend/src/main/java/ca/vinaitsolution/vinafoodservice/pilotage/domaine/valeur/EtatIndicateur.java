package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/**
 * État d'un indicateur lu (ADR 0141) : mesuré, ou indisponible parce que sa lecture a échoué ou dépassé sa borne — annoncé comme
 * tel, jamais remplacé par zéro, et sans éteindre les autres indicateurs du tableau.
 */
public enum EtatIndicateur {
    DISPONIBLE,
    INDISPONIBLE
}
