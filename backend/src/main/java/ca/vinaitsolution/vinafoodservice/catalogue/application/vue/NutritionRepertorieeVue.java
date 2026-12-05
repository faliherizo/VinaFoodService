package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

/**
 * Valeurs nutritives d'une denrée publiées aux autres modules (VF-05b) : base ({@code CENT_GRAMMES} ou {@code PORTION}), portion
 * déclarée pour la base {@code PORTION}, et quantité de chaque nutriment déclaré (code du tableau de la valeur nutritive → quantité
 * dans l'unité de l'étiquette). Un nutriment absent est inconnu, jamais nul.
 */
public record NutritionRepertorieeVue(String base, Optional<PortionVue> portion, Map<String, BigDecimal> nutriments) {

    public NutritionRepertorieeVue {
        nutriments = Map.copyOf(nutriments);
    }
}
