package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.Optional;
import java.util.UUID;

/** Unité « gramme » désignée par le tenant (absente tant qu'aucune) et la version des paramètres. */
public record ParametresNutritionVue(Optional<UUID> uniteMasseId, long version) {
}
