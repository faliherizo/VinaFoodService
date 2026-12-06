package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Empreinte d'un repas simulé : couverts, portions de chaque mets et coût exact (normalisés). Deux empreintes différentes disent
 * qu'une variation a touché le repas.
 */
public record RepasCalcule(int couverts, Map<RecetteId, BigDecimal> portions, BigDecimal cout) {

    public RepasCalcule {
        portions = portions.entrySet().stream().collect(Collectors.toUnmodifiableMap(Map.Entry::getKey,
                entree -> entree.getValue().stripTrailingZeros()));
        cout = Objects.requireNonNull(cout, "cout").stripTrailingZeros();
    }
}
