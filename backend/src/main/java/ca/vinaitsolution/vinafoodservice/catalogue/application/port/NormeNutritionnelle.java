package ca.vinaitsolution.vinafoodservice.catalogue.application.port;

import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutrimentPublieVue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Port publié par le catalogue (VF-05b) : le tableau de la valeur nutritive (nutriments dans l'ordre de l'étiquette, avec leur unité)
 * et la norme des valeurs quotidiennes appliquée par le tenant (ADR 0104), pour qu'une recette présente sa nutrition comme une
 * denrée.
 */
public interface NormeNutritionnelle {

    /** Code stable de la norme des valeurs quotidiennes (ex. {@code SANTE_CANADA}). */
    String reference();

    List<NutrimentPublieVue> nutriments();

    /** Pourcentage entier de la valeur quotidienne des nutriments qui en ont une ; un code inconnu est ignoré. */
    Map<String, Integer> pourcentages(Map<String, BigDecimal> quantites);
}
