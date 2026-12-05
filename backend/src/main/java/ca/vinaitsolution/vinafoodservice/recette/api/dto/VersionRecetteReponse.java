package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Version complète : contenu, rendement (EF-04), mise à l'échelle (EF-05), allergènes calculés (EF-03) de la composition
 * effective ; {@code estGabarit} si au moins une composante est substituable (EF-02).
 */
public record VersionRecetteReponse(int numero, String etat, Instant creeeLe, Instant activeeLe, Instant remplaceeLe, int portionsBase,
                                    QuantiteReponse portion, BigDecimal pertePreparation, BigDecimal perteCuisson, BigDecimal rendement,
                                    UUID modeCuissonId, Integer tempsPreparation, Integer tempsCuisson, BigDecimal temperatureCuisson,
                                    String consigneMaintien, BigDecimal temperatureMaintien, Integer dureeMaintien, EchelleReponse echelle,
                                    List<IngredientReponse> ingredients, List<String> etapes, List<UstensileReponse> ustensiles,
                                    List<AllergeneRecetteReponse> allergenes, boolean estGabarit) {
}
