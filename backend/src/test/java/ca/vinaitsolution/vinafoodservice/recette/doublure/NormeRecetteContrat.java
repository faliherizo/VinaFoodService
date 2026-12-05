package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.recette.application.port.NormeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.NutrimentNormeVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link NormeRecette} (couche anticorruption vers la norme du catalogue, ADR 0118), exécuté contre la doublure et
 * contre l'adaptateur sur la norme réelle (LSP) : une norme nommée, l'ordre de l'étiquette sans doublon avec l'unité de chaque
 * nutriment, et des pourcentages rendus seulement pour les codes du tableau — un code inconnu est ignoré.
 */
public interface NormeRecetteContrat {

    NormeRecette norme();

    @Test
    default void doitNommerLaNormeDesValeursQuotidiennes() {
        // Act
        String reference = norme().reference();

        // Assert
        assertThat(reference).isNotBlank();
    }

    @Test
    default void doitRendreLOrdreDeLEtiquetteSansDoublonAvecLUniteDeChaqueNutriment() {
        // Act
        List<NutrimentNormeVue> nutriments = norme().nutriments();

        // Assert
        assertThat(nutriments).isNotEmpty().extracting(NutrimentNormeVue::code).doesNotHaveDuplicates();
        assertThat(nutriments).allSatisfy(nutriment -> assertThat(nutriment.unite()).isNotBlank());
    }

    @Test
    default void doitIgnorerUnCodeInconnuDansLesPourcentages() {
        // Arrange
        Map<String, BigDecimal> quantites = Map.of(norme().nutriments().getFirst().code(), BigDecimal.TEN, "CODE_INCONNU",
                BigDecimal.ONE);

        // Act
        Map<String, Integer> pourcentages = norme().pourcentages(quantites);

        // Assert
        assertThat(pourcentages.keySet()).doesNotContain("CODE_INCONNU").isSubsetOf(quantites.keySet());
    }

    @Test
    default void doitNeRienRendreSansQuantite() {
        // Arrange
        Map<String, BigDecimal> aucune = Map.of();

        // Act
        Map<String, Integer> pourcentages = norme().pourcentages(aucune);

        // Assert
        assertThat(pourcentages).isEmpty();
    }
}
