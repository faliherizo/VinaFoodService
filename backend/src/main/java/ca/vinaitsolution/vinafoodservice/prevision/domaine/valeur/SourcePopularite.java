package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

/**
 * Critère publié par une estimation de popularité (ADR 0104), dans l'ordre de publication : les autres choix offerts, le site, la
 * saison, les contingents présents et leurs cédules, la fenêtre d'historique et le nombre de services retenus.
 */
public enum SourcePopularite {
    AUTRES_CHOIX,
    SITE,
    SAISON,
    CONTINGENT,
    CEDULE,
    HISTORIQUE,
    OBSERVATIONS
}
