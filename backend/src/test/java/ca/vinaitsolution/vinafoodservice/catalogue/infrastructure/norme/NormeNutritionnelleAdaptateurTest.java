package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.norme;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.NormeNutritionnelle;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutrimentPublieVue;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.NormeNutritionnelleContrat;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.politique.PolitiqueValeursQuotidiennesSanteCanada;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.norme.adaptateur.NormeNutritionnelleAdaptateur;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat {@link NormeNutritionnelleContrat} et norme retenue : le catalogue publie le tableau de la valeur nutritive et sa norme des valeurs quotidiennes (VF-05b, ADR 0118). */
class NormeNutritionnelleAdaptateurTest implements NormeNutritionnelleContrat {

    private final NormeNutritionnelleAdaptateur norme = new NormeNutritionnelleAdaptateur(new PolitiqueValeursQuotidiennesSanteCanada());

    @Override
    public NormeNutritionnelle norme() {
        return norme;
    }

    @Test
    void doitNommerLaNormeRetenueParLaConfiguration() {
        // Arrange
        String attendue = "SANTE_CANADA";

        // Act
        String reference = norme.reference();

        // Assert
        assertThat(reference).isEqualTo(attendue);
    }

    @Test
    void doitPublierLesNutrimentsDansLOrdreDeLEtiquetteAvecLeurUnite() {
        // Arrange
        int nombreDuTableau = 13;

        // Act
        List<NutrimentPublieVue> nutriments = norme.nutriments();

        // Assert
        assertThat(nutriments).hasSize(nombreDuTableau);
        assertThat(nutriments.getFirst()).isEqualTo(new NutrimentPublieVue("ENERGIE", "KCAL"));
        assertThat(nutriments).contains(new NutrimentPublieVue("SODIUM", "MG"), new NutrimentPublieVue("PROTEINES", "G"));
    }

    @Test
    void doitCalculerLePourcentageDesNutrimentsQuiEnOntUnEtIgnorerUnCodeInconnu() {
        // Arrange
        Map<String, BigDecimal> quantites = Map.of("SODIUM", new BigDecimal("1150"), "ENERGIE", new BigDecimal("120"),
                "VITAMINE_Z", BigDecimal.ONE);

        // Act
        Map<String, Integer> pourcentages = norme.pourcentages(quantites);

        // Assert
        assertThat(pourcentages).containsExactlyEntriesOf(Map.of("SODIUM", 50));
    }
}
