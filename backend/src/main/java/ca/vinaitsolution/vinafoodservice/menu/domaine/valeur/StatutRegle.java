package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

/**
 * Statut d'une règle active sur un cycle (ADR 0104) : conforme, non conforme (violations écrites), ou non évaluée parce que sa
 * stratégie n'est plus offerte par le logiciel — jamais ignorée en silence : une règle bloquante non évaluée bloque la soumission.
 */
public enum StatutRegle {
    CONFORME,
    NON_CONFORME,
    STRATEGIE_INDISPONIBLE
}
