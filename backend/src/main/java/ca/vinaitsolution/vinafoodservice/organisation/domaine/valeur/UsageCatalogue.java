package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

/**
 * Rôle que joue, pour la structure, un catalogue du tenant : il fournit les types de site ou les types de lieu de stockage.
 * Le logiciel ne connaît que ces deux usages ; le catalogue qui les remplit est désigné par le tenant (ADR 0005).
 */
public enum UsageCatalogue {
    TYPES_SITE,
    TYPES_LIEU
}
