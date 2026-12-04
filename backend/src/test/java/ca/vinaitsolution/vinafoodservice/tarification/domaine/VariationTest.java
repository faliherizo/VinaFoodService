package ca.vinaitsolution.vinafoodservice.tarification.domaine;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Variation;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Variation d'un prix (VF-03, CA-5) : pourcentage signé à une décimale, comparé en valeur absolue au seuil du tenant. */
class VariationTest {

    @ParameterizedTest
    @CsvSource({"10, 12.73, 27.3", "10, 7.5, -25.0", "3, 4, 33.3", "3, 5, 66.7", "8, 8, 0.0", "100, 100.05, 0.1", "100, 99.95, -0.1"})
    void doitCalculerLaVariationSigneeAuDixieme(String ancien, String nouveau, String attendue) {
        // Act
        Variation variation = Variation.entre(TarificationFabrique.montant(ancien), TarificationFabrique.montant(nouveau));

        // Assert
        assertThat(variation.pourcentage()).hasToString(attendue);
    }

    @ParameterizedTest
    @CsvSource({"12.25, 12.3", "-12.25, -12.3", "7, 7.0", "0.04, 0.0"})
    void doitArrondirLaVariationAuDixiemeLePlusProche(BigDecimal saisie, String attendue) {
        // Act
        Variation variation = new Variation(saisie);

        // Assert
        assertThat(variation.pourcentage()).hasToString(attendue);
    }

    @Test
    void doitExigerUnPourcentage() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Variation(null)).withMessage("pourcentage");
    }

    @ParameterizedTest
    @CsvSource({"25.1, true", "-25.1, true", "25.0, false", "-25.0, false", "0, false", "24.9, false"})
    void doitComparerLaValeurAbsolueAuSeuil(BigDecimal pourcentage, boolean attendu) {
        // Arrange
        Variation variation = new Variation(pourcentage);

        // Act
        boolean depasse = variation.depasse(new SeuilVariation(25));

        // Assert
        assertThat(depasse).isEqualTo(attendu);
    }
}
