package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.IngredientJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.SubstitutJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.UstensileVersionJpa;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Égalité des lignes d'une version (ADR 0113) : deux lignes ne sont égales que si toutes leurs colonnes concordent, la quantité
 * comparée par valeur (1.5 et 1.500 relus de la base sont la même ligne). Sinon une version active relue serait réécrite à chaque
 * enregistrement, ce que les déclencheurs de la base refusent.
 */
class LignesVersionJpaTest {

    private static final UUID DENREE = new UUID(0L, 1L);
    private static final UUID UNITE = new UUID(0L, 2L);
    private static final UUID AUTRE = new UUID(0L, 3L);

    static Stream<Arguments> comparaisons() {
        IngredientJpa ingredient = new IngredientJpa(DENREE, new BigDecimal("1.5"), UNITE, "en cubes");
        UstensileVersionJpa ustensile = new UstensileVersionJpa(UNITE, 2);
        SubstitutJpa substitut = new SubstitutJpa(new SubstitutJpa.Position(1, 1), DENREE, new BigDecimal("1.2"), UNITE);
        return Stream.of(
                Arguments.of(substitut, new SubstitutJpa(new SubstitutJpa.Position(1, 1), DENREE, new BigDecimal("1.200"), UNITE), true),
                Arguments.of(substitut, new SubstitutJpa(new SubstitutJpa.Position(2, 1), DENREE, new BigDecimal("1.2"), UNITE), false),
                Arguments.of(substitut, new SubstitutJpa(new SubstitutJpa.Position(1, 2), DENREE, new BigDecimal("1.2"), UNITE), false),
                Arguments.of(substitut, new SubstitutJpa(new SubstitutJpa.Position(1, 1), AUTRE, new BigDecimal("1.2"), UNITE), false),
                Arguments.of(substitut, new SubstitutJpa(new SubstitutJpa.Position(1, 1), DENREE, new BigDecimal("1.3"), UNITE), false),
                Arguments.of(substitut, new SubstitutJpa(new SubstitutJpa.Position(1, 1), DENREE, new BigDecimal("1.2"), AUTRE), false),
                Arguments.of(substitut, "tofu", false),
                Arguments.of(ingredient, new IngredientJpa(DENREE, new BigDecimal("1.500"), UNITE, "en cubes"), true),
                Arguments.of(ingredient, new IngredientJpa(AUTRE, new BigDecimal("1.5"), UNITE, "en cubes"), false),
                Arguments.of(ingredient, new IngredientJpa(DENREE, new BigDecimal("1.6"), UNITE, "en cubes"), false),
                Arguments.of(ingredient, new IngredientJpa(DENREE, new BigDecimal("1.5"), AUTRE, "en cubes"), false),
                Arguments.of(ingredient, new IngredientJpa(DENREE, new BigDecimal("1.5"), UNITE, null), false),
                Arguments.of(ingredient, "en cubes", false),
                Arguments.of(ustensile, new UstensileVersionJpa(UNITE, 2), true),
                Arguments.of(ustensile, new UstensileVersionJpa(AUTRE, 2), false),
                Arguments.of(ustensile, new UstensileVersionJpa(UNITE, 3), false),
                Arguments.of(ustensile, "louche", false));
    }

    @ParameterizedTest
    @MethodSource("comparaisons")
    void doitComparerToutesLesColonnesEtLaQuantiteParValeur(Object ligne, Object autre, boolean egal) {
        // Act
        boolean estEgal = ligne.equals(autre) && ligne.hashCode() == autre.hashCode();

        // Assert
        assertThat(estEgal).isEqualTo(egal);
    }
}
