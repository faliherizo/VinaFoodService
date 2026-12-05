package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.recette.application.port.NormeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.NutrimentNormeVue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Norme fictive : trois nutriments, 10 % de la valeur quotidienne pour le calcium déclaré. */
public final class NormeRecetteMemoire implements NormeRecette {

    @Override
    public String reference() {
        return "SANTE_CANADA";
    }

    @Override
    public List<NutrimentNormeVue> nutriments() {
        return List.of(new NutrimentNormeVue("ENERGIE", "KCAL"), new NutrimentNormeVue("PROTEINES", "G"),
                new NutrimentNormeVue("CALCIUM", "MG"));
    }

    @Override
    public Map<String, Integer> pourcentages(Map<String, BigDecimal> quantites) {
        return quantites.containsKey("CALCIUM") ? Map.of("CALCIUM", 10) : Map.of();
    }
}
