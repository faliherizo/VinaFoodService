package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.util.List;
import java.util.Optional;

/**
 * Valeurs nutritives d'une denrée (EF-30), nutriments dans l'ordre de l'étiquette. {@code reference} : norme des valeurs
 * quotidiennes appliquée (ADR 0104) ; absente tant que la lecture brute n'est pas enrichie par la requête.
 */
public record ValeursNutritivesVue(String base, Optional<PortionVue> portion, Optional<String> source, Optional<String> reference,
                                   List<NutrimentVue> nutriments) {

    public ValeursNutritivesVue {
        nutriments = List.copyOf(nutriments);
    }

    /** Les mêmes valeurs, avec la norme appliquée et les nutriments enrichis de leur pourcentage. */
    public ValeursNutritivesVue enrichies(String norme, List<NutrimentVue> avecPourcentages) {
        return new ValeursNutritivesVue(base, portion, source, Optional.of(norme), avecPourcentages);
    }
}
