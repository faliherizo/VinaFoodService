package ca.vinaitsolution.vinafoodservice.recette.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.IngredientNonConforme;
import ca.vinaitsolution.vinafoodservice.recette.domaine.service.CalculAllergenes;
import ca.vinaitsolution.vinafoodservice.recette.domaine.service.MiseALEchelle;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneCalcule;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Services du domaine : mise à l'échelle arrondie une seule fois (EF-05) et allergènes calculés (EF-03, ADR 0113). */
class RecetteServicesTest {

    private static final AllergeneId LAIT = new AllergeneId(UUID.fromString("00000000-0000-4000-8000-0000000000a1"));
    private static final AllergeneId BLE = new AllergeneId(UUID.fromString("00000000-0000-4000-8000-0000000000a2"));
    private static final AllergeneId NOIX = new AllergeneId(UUID.fromString("00000000-0000-4000-8000-0000000000a3"));

    @Test
    void doitMettreALEchelleEnArrondissantUneSeuleFoisAuMillieme() {
        // Arrange
        MiseALEchelle echelle = MiseALEchelle.de(new Portions(10), 148);

        // Act
        List<BigDecimal> quantites = List.of(echelle.quantite(new BigDecimal("1.5")), echelle.quantite(new BigDecimal("0.06")),
                echelle.enUnitePrincipale(new BigDecimal("500"), new BigDecimal("0.001")), echelle.facteur());

        // Assert
        assertThat(quantites).extracting(BigDecimal::toPlainString).containsExactly("22.2", "0.888", "7.4", "14.8");
        assertThat(echelle.portions()).isEqualTo(148);
    }

    @Test
    void doitArrondirAuDemiSuperieurEtAfficherLeFacteurAQuatreDecimales() {
        // Arrange
        MiseALEchelle echelle = MiseALEchelle.de(new Portions(3), 1);

        // Act
        List<BigDecimal> valeurs = List.of(echelle.facteur(), echelle.quantite(new BigDecimal("0.0015")), echelle.quantite(BigDecimal.TEN));

        // Assert
        assertThat(valeurs).extracting(BigDecimal::toPlainString).containsExactly("0.3333", "0.001", "3.333");
    }

    @Test
    void doitRendreUnEntierSansExposantNiZeroInutile() {
        // Arrange
        MiseALEchelle echelle = MiseALEchelle.de(new Portions(10), 100);

        // Act
        BigDecimal quantite = echelle.quantite(new BigDecimal("50"));

        // Assert
        assertThat(quantite.toString()).isEqualTo("500");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 100_001})
    void doitRefuserDesPortionsAProduireHorsBornes(int portions) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> MiseALEchelle.de(new Portions(10), portions))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("portions", "recette.echelle.portions-invalides"));
    }

    @Test
    void doitRetenirLaPresenceLaPlusForteEtNommerLesDenreesSources() {
        // Arrange
        Map<DenreeId, Map<AllergeneId, PresenceAllergene>> catalogue = Map.of(
                RecetteFabrique.LAIT, Map.of(LAIT, PresenceAllergene.CONTIENT),
                RecetteFabrique.FARINE, Map.of(BLE, PresenceAllergene.CONTIENT, LAIT, PresenceAllergene.TRACES),
                RecetteFabrique.POULET, Map.of(NOIX, PresenceAllergene.TRACES));

        // Act
        List<AllergeneCalcule> calcules = CalculAllergenes.calculer(List.of(RecetteFabrique.POULET, RecetteFabrique.LAIT,
                RecetteFabrique.FARINE, RecetteFabrique.LAIT), catalogue);

        // Assert
        assertThat(calcules).extracting(AllergeneCalcule::allergene, AllergeneCalcule::presence, AllergeneCalcule::denrees)
                .containsExactly(tuple(LAIT, PresenceAllergene.CONTIENT, List.of(RecetteFabrique.LAIT, RecetteFabrique.FARINE)),
                        tuple(BLE, PresenceAllergene.CONTIENT, List.of(RecetteFabrique.FARINE)),
                        tuple(NOIX, PresenceAllergene.TRACES, List.of(RecetteFabrique.POULET)));
    }

    @Test
    void doitIgnorerUneDenreeInconnueDuCatalogue() {
        // Act
        List<AllergeneCalcule> calcules = CalculAllergenes.calculer(List.of(RecetteFabrique.POULET), Map.of());

        // Assert
        assertThat(calcules).isEmpty();
    }

    @Test
    void doitNommerLesCodesDesIngredientsNonConformes() {
        // Act
        List<String> codes = List.of(IngredientNonConforme.denreeRetiree().code(), IngredientNonConforme.uniteSansConversion().code());

        // Assert
        assertThat(codes).containsExactly("recette.ingredient.denree-retiree", "recette.ingredient.unite-sans-conversion");
    }
}
