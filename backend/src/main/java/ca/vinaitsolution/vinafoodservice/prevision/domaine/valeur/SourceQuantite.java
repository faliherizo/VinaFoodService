package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

/**
 * Facteur publié par une quantité recommandée (ADR 0104), dans l'ordre du calcul : la fréquentation prévue du repas, la popularité
 * du mets, la consommation observée par convive, puis les surplus utilisables.
 */
public enum SourceQuantite {
    FREQUENTATION,
    POPULARITE,
    CONSOMMATION,
    SURPLUS
}
