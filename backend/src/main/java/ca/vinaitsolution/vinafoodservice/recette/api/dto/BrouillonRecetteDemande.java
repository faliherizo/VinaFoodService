package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Contenu complet du brouillon (EF-03, EF-04, EF-06) ; une liste absente est vide. */
public record BrouillonRecetteDemande(Integer portionsBase, PortionDemande portion, BigDecimal pertePreparation, BigDecimal perteCuisson, UUID modeCuissonId,
                               Integer tempsPreparation, Integer tempsCuisson, BigDecimal temperatureCuisson, String consigneMaintien,
                               BigDecimal temperatureMaintien, Integer dureeMaintien, List<IngredientDemande> ingredients, List<String> etapes,
                               List<UstensileDemande> ustensiles) {
}
