package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/**
 * Analyse ou recommandation qu'une anomalie peut fausser (EF-63) : la prévision des présences, la popularité des plats, les
 * quantités recommandées, les besoins des commandes, les rapports de coûts, les écarts d'inventaire.
 */
public enum AnalyseFaussee {
    PREVISION_PRESENCES,
    POPULARITE,
    QUANTITES_RECOMMANDEES,
    BESOINS_COMMANDES,
    RAPPORTS_COUTS,
    ECARTS_INVENTAIRE
}
