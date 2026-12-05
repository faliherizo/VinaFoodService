package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.politique.PolitiqueValeursQuotidiennesSanteCanada;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.norme.adaptateur.NormeNutritionnelleAdaptateur;
import ca.vinaitsolution.vinafoodservice.recette.application.port.NormeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.NutrimentNormeVue;
import ca.vinaitsolution.vinafoodservice.recette.doublure.NormeRecetteContrat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.politique.PolitiqueArrondiEtiquetage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.politique.PolitiqueArrondiEtiquetageSanteCanada;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.catalogue.adaptateur.NormeRecetteAdaptateur;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * L'adaptateur sur la norme réelle du catalogue respecte le contrat du port ; la stratégie d'arrondi retenue suit la même norme
 * et arrondit chaque nutriment du tableau (ADR 0118) : un nutriment ajouté au catalogue sans palier ferait échouer cet essai.
 */
class NormeRecetteAdaptateurTest implements NormeRecetteContrat {

    private final NormeRecetteAdaptateur norme = new NormeRecetteAdaptateur(
            new NormeNutritionnelleAdaptateur(new PolitiqueValeursQuotidiennesSanteCanada()));
    private final PolitiqueArrondiEtiquetage arrondi = new PolitiqueArrondiEtiquetageSanteCanada();

    @Override
    public NormeRecette norme() {
        return norme;
    }

    @Test
    void doitSuivreLaMemeNormeQueLArrondiDeLEtiquette() {
        // Act
        String reference = norme.reference();

        // Assert
        assertThat(reference).isEqualTo(arrondi.reference());
    }

    @Test
    void doitArrondirChaqueNutrimentDuTableau() {
        // Arrange
        BigDecimal brute = new BigDecimal("0.123456");
        List<String> codes = norme.nutriments().stream().map(NutrimentNormeVue::code).toList();

        // Act
        List<BigDecimal> arrondies = codes.stream().map(code -> arrondi.arrondir(code, brute)).toList();

        // Assert
        assertThat(arrondies).hasSameSizeAs(codes).allSatisfy(valeur -> assertThat(valeur).isNotEqualByComparingTo(brute));
    }
}
