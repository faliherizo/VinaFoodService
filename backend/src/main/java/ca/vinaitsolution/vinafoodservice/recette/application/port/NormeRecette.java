package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.recette.application.vue.NutrimentNormeVue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Tableau de la valeur nutritive et norme des valeurs quotidiennes vus du bottin (anticorruption vers {@code NormeNutritionnelle}). */
public interface NormeRecette {

    /** Code de la norme des valeurs quotidiennes (ex. {@code SANTE_CANADA}). */
    String reference();

    /** Nutriments dans l'ordre de l'étiquette, avec leur unité. */
    List<NutrimentNormeVue> nutriments();

    /** Pourcentage entier de la valeur quotidienne des nutriments qui en ont une. */
    Map<String, Integer> pourcentages(Map<String, BigDecimal> quantites);
}
