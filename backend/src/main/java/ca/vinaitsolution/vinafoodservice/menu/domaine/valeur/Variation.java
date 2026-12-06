package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

/**
 * Hypothèse d'un scénario de simulation (VF-20, EF-28 ; ADR 0151) : appliquée au calcul seulement, jamais aux données réelles.
 * Chaque variation publie son effet sur chaque indicateur, dans l'ordre où elle est appliquée.
 */
public sealed interface Variation permits RemplacementMets, VariationPresences, VariationPrix, VariationPart {

    /** Nature stable, traduite par le client. */
    String nature();
}
