package ca.vinaitsolution.vinafoodservice.catalogue.domaine.politique;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Stratégie des valeurs quotidiennes de référence (EF-30, ADR 0104) : le pourcentage de la valeur quotidienne de chaque nutriment
 * déclaré qui en a une. Choisie par la configuration ; une autre norme (américaine, par exemple) s'ajoute par une implémentation de
 * plus, sans toucher aux gestionnaires. Le code de la stratégie est publié avec les pourcentages.
 */
public interface PolitiqueValeursQuotidiennes {

    /** Code stable de la norme appliquée (ex. {@code SANTE_CANADA}). */
    String reference();

    /** Pourcentage entier de la valeur quotidienne, pour les seuls nutriments déclarés qui en ont une. */
    Map<Nutriment, Integer> pourcentages(Map<Nutriment, BigDecimal> quantites);
}
