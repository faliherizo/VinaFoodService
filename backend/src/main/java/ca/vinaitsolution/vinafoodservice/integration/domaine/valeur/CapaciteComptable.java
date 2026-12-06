package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/**
 * Échange qu'assure le connecteur financier (VF-27, EF-56, ENF-04) : budgets, factures et paiements reçus de la plateforme
 * d'intégration comptable (I7, I8) ; engagements et demandes de crédit ou de charge qui lui sont envoyés (I7, I9).
 */
public enum CapaciteComptable {
    BUDGETS,
    FACTURES,
    PAIEMENTS,
    ENGAGEMENTS,
    DEMANDES
}
