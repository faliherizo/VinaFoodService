package ca.vinaitsolution.vinafoodservice.catalogue.doublure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.NormeNutritionnelle;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutrimentPublieVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port publié {@link NormeNutritionnelle} (VF-05b, ADR 0118), exécuté contre chaque implémentation (LSP) : une norme
 * nommée, un tableau ordonné de nutriments distincts avec leur unité, et des pourcentages entiers rendus seulement pour des codes du
 * tableau qui en ont une — un code inconnu est ignoré, jamais une erreur.
 */
public interface NormeNutritionnelleContrat {

    NormeNutritionnelle norme();

    @Test
    default void doitNommerSaNorme() {
        // Act
        String reference = norme().reference();

        // Assert
        assertThat(reference).isNotBlank();
    }

    @Test
    default void doitPublierDesNutrimentsDistinctsAvecLeurUnite() {
        // Act
        List<NutrimentPublieVue> nutriments = norme().nutriments();

        // Assert
        assertThat(nutriments).isNotEmpty().extracting(NutrimentPublieVue::code).doesNotHaveDuplicates();
        assertThat(nutriments).allSatisfy(nutriment -> assertThat(nutriment.unite()).isNotBlank());
    }

    @Test
    default void doitRendreDesPourcentagesSeulementPourLesCodesDuTableau() {
        // Arrange
        Map<String, BigDecimal> quantites = Map.of(norme().nutriments().getFirst().code(), BigDecimal.TEN, "CODE_INCONNU",
                BigDecimal.ONE);

        // Act
        Map<String, Integer> pourcentages = norme().pourcentages(quantites);

        // Assert
        assertThat(pourcentages.keySet()).doesNotContain("CODE_INCONNU").isSubsetOf(quantites.keySet());
        assertThat(pourcentages.values()).allSatisfy(pourcentage -> assertThat(pourcentage).isNotNegative());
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
