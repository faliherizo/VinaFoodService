package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PresenceAllergene;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Denrée du catalogue vue du bottin (couche anticorruption) : code, nom, état, catégorie, unité principale, conversions vers l'unité
 * principale (ADR 0108) et allergènes déclarés.
 */
public record DenreeIngredientVue(UUID id, String code, String nom, boolean estActive, UUID categorieId, UUID unitePrincipaleId,
                                  Map<UUID, BigDecimal> conversions, Map<AllergeneId, PresenceAllergene> allergenes) {

    public DenreeIngredientVue {
        conversions = Map.copyOf(conversions);
        allergenes = Map.copyOf(allergenes);
    }

    /** Facteur vers l'unité principale : 1 pour l'unité principale, celui de la conversion sinon ; vide si inconvertible. */
    public Optional<BigDecimal> facteurVersPrincipale(UUID unite) {
        return unite.equals(unitePrincipaleId) ? Optional.of(BigDecimal.ONE) : Optional.ofNullable(conversions.get(unite));
    }

    /** Unités dans lesquelles un ingrédient de cette denrée se saisit : l'unité principale d'abord, puis ses conversions. */
    public Set<UUID> unitesAdmises() {
        Set<UUID> unites = new LinkedHashSet<>();
        unites.add(unitePrincipaleId);
        unites.addAll(conversions.keySet().stream().sorted().collect(Collectors.toList()));
        return unites;
    }
}
