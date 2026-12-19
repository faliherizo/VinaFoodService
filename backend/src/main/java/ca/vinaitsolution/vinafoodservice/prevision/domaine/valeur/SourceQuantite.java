package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

/**
 * Facteur publié par une quantité recommandée (ADR 0104), dans l'ordre du calcul : la fréquentation prévue du repas, la popularité
 * du mets, la consommation observée par convive, puis les surplus utilisables ; enfin les services écartés de la consommation
 * parce que leur présence ou leur production est exclue des calculs (VF-39), sans effet propre.
 */
public enum SourceQuantite {
    FREQUENTATION,
    POPULARITE,
    CONSOMMATION,
    SURPLUS,
    EXCLUSIONS
}
