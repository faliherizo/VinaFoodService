package ca.vinaitsolution.vinafoodservice.recette.api.mappeur;

import ca.vinaitsolution.vinafoodservice.recette.api.dto.IngredientExcluReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.NutrimentRecetteReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.NutritionVersionReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.ParametresNutritionReponse;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.NutritionVersionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ParametresNutritionVue;

/** Vues de la valeur nutritive vers les réponses de l'API (VF-05b). */
public final class NutritionRecetteMappeur {

    private NutritionRecetteMappeur() {
    }

    public static ParametresNutritionReponse parametres(ParametresNutritionVue vue) {
        return new ParametresNutritionReponse(vue.uniteMasseId().orElse(null), vue.version());
    }

    public static NutritionVersionReponse nutrition(NutritionVersionVue vue) {
        return new NutritionVersionReponse(vue.uniteMasseDesignee(), vue.portionsBase(), vue.arrondi(), vue.valeursQuotidiennes(),
                vue.nutriments().stream().map(nutriment -> new NutrimentRecetteReponse(nutriment.nutriment(), nutriment.unite(),
                        nutriment.parPortion(), nutriment.arrondie(), nutriment.pourcentageValeurQuotidienne().orElse(null),
                        nutriment.estComplet(), nutriment.denreesManquantes())).toList(),
                vue.exclus().stream().map(exclu -> new IngredientExcluReponse(exclu.rang(), exclu.nom(), exclu.cause().name())).toList());
    }
}
