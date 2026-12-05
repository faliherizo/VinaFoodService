package ca.vinaitsolution.vinafoodservice.recette.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.ParametresNutrition;
import ca.vinaitsolution.vinafoodservice.recette.domaine.politique.PolitiqueArrondiEtiquetageSanteCanada;
import ca.vinaitsolution.vinafoodservice.recette.domaine.service.CalculNutrition;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.CauseExclusion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeNutritive;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.IngredientExclu;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.IngredientNutritif;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NutrimentCalcule;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NutritionCalculee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ValeursDenree;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Valeur nutritive de la recette (VF-05b, ADR 0118) : unité « gramme », pesée, somme par portion, complétude, arrondis. */
class NutritionRecetteTest {

    private static final UniteId G = new UniteId(UUID.fromString("00000000-0000-4000-8000-00000000a009"));
    private static final UniteId UNITE = new UniteId(UUID.fromString("00000000-0000-4000-8000-00000000a00a"));
    private static final List<String> ORDRE = List.of("ENERGIE", "PROTEINES", "CALCIUM", "FER");

    /** Poulet en kg, 1 g = 0,001 kg ; 120 kcal et 22,5 g de protéines pour 100 g. */
    private static DenreeNutritive poulet() {
        return new DenreeNutritive("Poulet", RecetteFabrique.KG, Map.of(G, new BigDecimal("0.001")), Optional.of(ValeursDenree.pourCentGrammes(
                Map.of("ENERGIE", new BigDecimal("120"), "PROTEINES", new BigDecimal("22.5")))));
    }

    /** Lait en l, 1 ml = 0,001 l, 1 g = 0,00097 l ; par portion de 250 ml : 130 kcal, 9 g de protéines, 300 mg de calcium. */
    private static DenreeNutritive lait() {
        return new DenreeNutritive("Lait 2 %", RecetteFabrique.L, Map.of(RecetteFabrique.ML, new BigDecimal("0.001"), G, new BigDecimal("0.00097")),
                Optional.of(ValeursDenree.parPortion(new Quantite(new BigDecimal("250"), RecetteFabrique.ML), Map.of("ENERGIE",
                        new BigDecimal("130"), "PROTEINES", new BigDecimal("9"), "CALCIUM", new BigDecimal("300")))));
    }

    private static DenreeNutritive dinde() {
        return new DenreeNutritive("Dinde", RecetteFabrique.KG, Map.of(G, new BigDecimal("0.001")), Optional.empty());
    }

    private static IngredientNutritif ingredient(int rang, String quantite, UniteId unite, DenreeNutritive denree) {
        return new IngredientNutritif(rang, new Quantite(new BigDecimal(quantite), unite), denree);
    }

    @Test
    void doitNeDesignerAucuneUniteParDefautALaVersionZero() {
        // Arrange
        var locataire = RecetteFabrique.locataire();

        // Act
        ParametresNutrition parametres = ParametresNutrition.parDefaut(locataire);

        // Assert
        assertThat(parametres.uniteMasse()).isEmpty();
        assertThat(parametres.revision().version().numero()).isZero();
    }

    @Test
    void doitDesignerLUniteGrammeSurLaVersionLue() {
        // Arrange
        ParametresNutrition parametres = ParametresNutrition.parDefaut(RecetteFabrique.locataire());

        // Act
        ParametresNutrition designes = parametres.designer(G, RecetteFabrique.modification(0));

        // Assert
        assertThat(designes.uniteMasse()).contains(G);
        assertThat(designes.revision().version().numero()).isEqualTo(1);
        assertThat(designes.revision().auteur()).contains(RecetteFabrique.AUTEUR);
    }

    @Test
    void doitRefuserUneDesignationSurUneVersionDepassee() {
        // Arrange
        ParametresNutrition designes = ParametresNutrition.parDefaut(RecetteFabrique.locataire()).designer(G, RecetteFabrique.modification(0));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> designes.designer(G, RecetteFabrique.modification(0)));
    }

    @ParameterizedTest
    @CsvSource({"1.5, a001, 1500", "250, a009, 250", "300, a003, "})
    void doitPeserParLesConversionsDeLaDenree(String quantite, String unite, BigDecimal attendue) {
        // Arrange
        Quantite saisie = new Quantite(new BigDecimal(quantite), new UniteId(UUID.fromString("00000000-0000-4000-8000-00000000" + unite)));

        // Act
        Optional<BigDecimal> masse = poulet().masse(saisie, G);

        // Assert
        assertThat(masse.map(BigDecimal::stripTrailingZeros)).isEqualTo(Optional.ofNullable(attendue).map(BigDecimal::stripTrailingZeros));
    }

    @Test
    void doitPeserUneQuantiteDejaEnGrammesSansConversionDeclaree() {
        // Arrange
        DenreeNutritive sansConversion = new DenreeNutritive("Épices", UNITE, Map.of(), Optional.empty());

        // Act
        Optional<BigDecimal> masse = sansConversion.masse(new Quantite(new BigDecimal("12.5"), G), G);

        // Assert
        assertThat(masse).contains(new BigDecimal("12.5"));
    }

    @Test
    void doitCompterUnePortionDeclareeEnGrammesSansConversionDeclaree() {
        // Arrange
        DenreeNutritive barre = new DenreeNutritive("Barre", UNITE, Map.of(), Optional.of(ValeursDenree.parPortion(
                new Quantite(new BigDecimal("40"), G), Map.of("ENERGIE", new BigDecimal("200")))));
        List<IngredientNutritif> ingredients = List.of(ingredient(1, "80", G, barre));

        // Act
        NutritionCalculee calculee = CalculNutrition.calculer(ingredients, G, new Portions(2), ORDRE);

        // Assert
        assertThat(calculee.exclus()).isEmpty();
        assertThat(calculee.nutriments()).singleElement().satisfies(nutriment -> {
            assertThat(nutriment.parPortion()).isEqualByComparingTo("200");
            assertThat(nutriment.estComplet()).isTrue();
        });
    }

    @Test
    void doitTenirLaMasseInconnueSansConversionVersLeGramme() {
        // Arrange
        DenreeNutritive sansGramme = new DenreeNutritive("Biscuits", UNITE, Map.of(), Optional.empty());

        // Act
        Optional<BigDecimal> masse = sansGramme.masse(new Quantite(BigDecimal.TEN, UNITE), G);

        // Assert
        assertThat(masse).isEmpty();
    }

    @Test
    void doitSommerParPortionChaqueNutrimentDansLOrdreDeLEtiquette() {
        // Arrange
        List<IngredientNutritif> ingredients = List.of(ingredient(1, "1.5", RecetteFabrique.KG, poulet()),
                ingredient(2, "300", RecetteFabrique.ML, lait()));

        // Act
        NutritionCalculee calculee = CalculNutrition.calculer(ingredients, G, new Portions(10), ORDRE);

        // Assert
        assertThat(calculee.exclus()).isEmpty();
        assertThat(calculee.nutriments()).extracting(NutrimentCalcule::nutriment, NutrimentCalcule::estComplet, NutrimentCalcule::denreesManquantes)
                .containsExactly(tuple("ENERGIE", true, List.of()), tuple("PROTEINES", true, List.of()), tuple("CALCIUM", false, List.of("Poulet")));
        assertThat(calculee.nutriments()).extracting(NutrimentCalcule::parPortion).map(BigDecimal::toPlainString)
                .containsExactly("195.600", "34.830", "36.000");
    }

    @Test
    void doitNommerLIngredientSansValeursEtRendreLesNutrimentsPartiels() {
        // Arrange
        List<IngredientNutritif> ingredients = List.of(ingredient(1, "1.5", RecetteFabrique.KG, dinde()),
                ingredient(2, "300", RecetteFabrique.ML, lait()));

        // Act
        NutritionCalculee calculee = CalculNutrition.calculer(ingredients, G, new Portions(10), ORDRE);

        // Assert
        assertThat(calculee.exclus()).containsExactly(new IngredientExclu(1, "Dinde", CauseExclusion.VALEURS_ABSENTES));
        assertThat(calculee.nutriments()).first().satisfies(energie -> {
            assertThat(energie.parPortion()).isEqualByComparingTo("15.6");
            assertThat(energie.estComplet()).isFalse();
            assertThat(energie.denreesManquantes()).containsExactly("Dinde");
        });
    }

    @Test
    void doitNommerLIngredientQuiNeSePesePasSansLeCompterAZero() {
        // Arrange
        DenreeNutritive laitSansGramme = new DenreeNutritive("Lait 2 %", RecetteFabrique.L, Map.of(RecetteFabrique.ML, new BigDecimal("0.001")),
                lait().valeurs());
        List<IngredientNutritif> ingredients = List.of(ingredient(1, "300", RecetteFabrique.ML, laitSansGramme),
                ingredient(2, "300", RecetteFabrique.ML, laitSansGramme));

        // Act
        NutritionCalculee calculee = CalculNutrition.calculer(ingredients, G, new Portions(10), ORDRE);

        // Assert
        assertThat(calculee.exclus()).extracting(IngredientExclu::rang, IngredientExclu::cause)
                .containsExactly(tuple(1, CauseExclusion.MASSE_INCONNUE), tuple(2, CauseExclusion.MASSE_INCONNUE));
        assertThat(calculee.nutriments()).first().satisfies(energie -> {
            assertThat(energie.parPortion()).isEqualByComparingTo("0");
            assertThat(energie.estComplet()).isFalse();
            assertThat(energie.denreesManquantes()).containsExactly("Lait 2 %");
        });
    }

    @Test
    void doitTenirPourInconnueLaMasseDUnePortionDeclareeInconvertible() {
        // Arrange
        DenreeNutritive portionEnUnites = new DenreeNutritive("Muffin", RecetteFabrique.KG, Map.of(G, new BigDecimal("0.001")),
                Optional.of(ValeursDenree.parPortion(new Quantite(BigDecimal.ONE, UNITE), Map.of("ENERGIE", new BigDecimal("400")))));

        // Act
        NutritionCalculee calculee = CalculNutrition.calculer(List.of(ingredient(1, "1", RecetteFabrique.KG, portionEnUnites)), G,
                new Portions(4), ORDRE);

        // Assert
        assertThat(calculee.exclus()).containsExactly(new IngredientExclu(1, "Muffin", CauseExclusion.MASSE_INCONNUE));
    }

    @Test
    void doitOmettreLeNutrimentQuAucuneDenreeNeDeclare() {
        // Arrange
        List<IngredientNutritif> ingredients = List.of(ingredient(1, "1.5", RecetteFabrique.KG, poulet()));

        // Act
        NutritionCalculee calculee = CalculNutrition.calculer(ingredients, G, new Portions(10), ORDRE);

        // Assert
        assertThat(calculee.nutriments()).extracting(NutrimentCalcule::nutriment).containsExactly("ENERGIE", "PROTEINES");
    }

    @Test
    void doitAdditionnerDeuxIngredientsDeLaMemeDenree() {
        // Arrange
        List<IngredientNutritif> ingredients = List.of(ingredient(1, "1", RecetteFabrique.KG, poulet()),
                ingredient(2, "0.5", RecetteFabrique.KG, poulet()));

        // Act
        NutritionCalculee calculee = CalculNutrition.calculer(ingredients, G, new Portions(3), List.of("ENERGIE"));

        // Assert
        assertThat(calculee.nutriments()).singleElement().extracting(NutrimentCalcule::parPortion).isEqualTo(new BigDecimal("600.000"));
    }

    @ParameterizedTest
    @CsvSource({"ENERGIE, 4.4, 4", "ENERGIE, 5, 5", "ENERGIE, 47.4, 45", "ENERGIE, 50, 50", "ENERGIE, 50.1, 50", "ENERGIE, 195.6, 200",
            "LIPIDES, 0.44, 0.4", "LIPIDES_SATURES, 0.5, 0.5", "LIPIDES_TRANS, 5, 5", "LIPIDES, 5.4, 5", "CHOLESTEROL, 73, 75",
            "SODIUM, 4.4, 4", "SODIUM, 140, 140", "SODIUM, 141, 140", "POTASSIUM, 7, 5", "GLUCIDES, 0.46, 0.5", "FIBRES, 12.5, 13",
            "SUCRES, 0.04, 0", "PROTEINES, 34.83, 35", "CALCIUM, 36, 40", "FER, 4.64, 4.6", "VITAMINE_Z, 1.234, 1.234"})
    void doitArrondirSelonLesPaliersDeLEtiquetteCanadienne(String nutriment, BigDecimal valeur, BigDecimal attendue) {
        // Arrange
        PolitiqueArrondiEtiquetageSanteCanada politique = new PolitiqueArrondiEtiquetageSanteCanada();

        // Act
        BigDecimal arrondie = politique.arrondir(nutriment, valeur);

        // Assert
        assertThat(arrondie).isEqualByComparingTo(attendue);
    }

    @Test
    void doitNommerLaNormeDArrondi() {
        // Arrange
        PolitiqueArrondiEtiquetageSanteCanada politique = new PolitiqueArrondiEtiquetageSanteCanada();

        // Act
        String reference = politique.reference();

        // Assert
        assertThat(reference).isEqualTo("SANTE_CANADA");
    }
}
