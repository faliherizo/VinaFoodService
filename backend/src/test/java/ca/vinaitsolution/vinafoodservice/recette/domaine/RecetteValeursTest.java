package ca.vinaitsolution.vinafoodservice.recette.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneCalcule;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Consigne;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Cuisson;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Duree;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.JalonsVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.MaintienQualite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NomMets;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Perte;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Pertes;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portionnement;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Precision;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Preparation;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Temperature;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UstensileId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UstensileService;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Objets valeur du bottin (EF-01, EF-03 à EF-06) : bornes, erreurs par champ, formes canoniques. */
class RecetteValeursTest {

    @Test
    void doitNormaliserLeNomDuMetsSansCasseNiEspacesMultiples() {
        // Arrange
        NomMets nom = new NomMets("  Poulet   À la CRÈME ");

        // Act
        String normalise = nom.normalise();

        // Assert
        assertThat(nom.valeur()).isEqualTo("Poulet   À la CRÈME");
        assertThat(normalise).isEqualTo("poulet à la crème");
    }

    @Test
    void doitDonnerALaRechercheLaMemeCleQueLeNomSansExigerSesBornes() {
        // Arrange
        String recherche = " \u0065\u0301   P ";

        // Act
        String cle = NomMets.cle(recherche);

        // Assert
        assertThat(cle).isEqualTo("\u00e9 p");
        assertThat(NomMets.cle("  Poulet   À la CRÈME ")).isEqualTo(new NomMets("Poulet À la crème").normalise());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"x", " x ", "Poulet\u0007", "Poulet\ncrème"})
    void doitRefuserUnNomDeMetsInvalide(String nom) {
        // Act
        List<List<ErreurChamp>> erreurs = List.of(erreurs(() -> new NomMets(nom)));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("nom", "recette.mets.nom-invalide")));
    }

    @Test
    void doitRefuserUnNomDeMetsTropLong() {
        // Act
        List<List<ErreurChamp>> erreurs = List.of(erreurs(() -> new NomMets("n".repeat(121))));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("nom", "recette.mets.nom-invalide")));
    }

    @Test
    void doitAdmettreLesBornesDesPortions() {
        // Act
        List<Integer> valeurs = List.of(new Portions(1).valeur(), Portions.lire(10_000).valeur());

        // Assert
        assertThat(valeurs).containsExactly(1, 10_000);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, 10_001, -3})
    void doitRefuserDesPortionsHorsBornes(Integer portions) {
        // Act
        List<List<ErreurChamp>> erreurs = List.of(erreurs(() -> Portions.lire(portions)));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("portionsBase", "recette.portions.invalides")));
    }

    @Test
    void doitRendreUneQuantiteCanonique() {
        // Act
        Quantite quantite = Quantite.dIngredient(new BigDecimal("1500.000"), RecetteFabrique.KG);

        // Assert
        assertThat(quantite.valeur()).isEqualByComparingTo("1500").hasToString("1500");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "0.0001", "100000.001", "-1"})
    void doitRefuserUneQuantiteDIngredientHorsBornes(BigDecimal quantite) {
        // Act
        List<List<ErreurChamp>> erreurs = List.of(erreurs(() -> Quantite.dIngredient(quantite, RecetteFabrique.KG)));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("ingredients", "recette.ingredient.quantite-invalide")));
    }

    @Test
    void doitBornerLaPortionA10000() {
        // Act
        List<List<ErreurChamp>> erreurs = List.of(erreurs(() -> Quantite.dePortion(new BigDecimal("10000.001"), RecetteFabrique.KG)));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("portion", "recette.portion.invalide")));
    }

    @Test
    void doitRefuserUneQuantiteConstruiteHorsBornes() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Quantite(BigDecimal.ZERO, RecetteFabrique.KG));
    }

    @Test
    void doitCalculerLeRendementDesPertes() {
        // Arrange
        Pertes pertes = new Pertes(Perte.lire(new BigDecimal("5.0"), "pertePreparation"), Perte.lire(BigDecimal.TEN, "perteCuisson"));

        // Act
        BigDecimal rendement = pertes.rendement();

        // Assert
        assertThat(rendement).isEqualByComparingTo("85.50");
        assertThat(Pertes.AUCUNE.rendement()).isEqualByComparingTo("100");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"95.1", "-0.1", "5.25"})
    void doitRefuserUnePerteHorsBornes(BigDecimal perte) {
        // Act
        List<List<ErreurChamp>> erreurs = List.of(erreurs(() -> Perte.lire(perte, "perteCuisson")));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("perteCuisson", "recette.perte.invalide")));
    }

    @Test
    void doitRefuserUnePerteConstruiteHorsBornes() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Perte(new BigDecimal("96")));
    }

    @Test
    void doitLireUneTemperatureNegativeAUneDecimale() {
        // Act
        Temperature temperature = Temperature.lire(new BigDecimal("-18.0"), "temperatureMaintien");

        // Assert
        assertThat(temperature.degres()).hasToString("-18");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"350.1", "-50.1", "60.25"})
    void doitRefuserUneTemperatureHorsBornes(BigDecimal degres) {
        // Act
        List<List<ErreurChamp>> erreurs = List.of(erreurs(() -> Temperature.lire(degres, "temperatureCuisson")));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("temperatureCuisson", "recette.temperature.invalide")));
    }

    @Test
    void doitRefuserUneTemperatureConstruiteHorsBornes() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Temperature(new BigDecimal("400")));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 1_441})
    void doitRefuserUneDureeHorsBornes(int minutes) {
        // Act
        List<List<ErreurChamp>> erreurs = List.of(erreurs(() -> Duree.lire(minutes, "tempsCuisson")));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("tempsCuisson", "recette.duree.invalide")));
        assertThatIllegalArgumentException().isThrownBy(() -> new Duree(minutes));
    }

    @Test
    void doitAdmettreLesBornesDUneDuree() {
        // Act
        List<Integer> minutes = List.of(Duree.lire(0, "tempsCuisson").minutes(), Duree.lire(1_440, "tempsCuisson").minutes());

        // Assert
        assertThat(minutes).containsExactly(0, 1_440);
    }

    @Test
    void doitRetirerLesEspacesDeBordDesTextes() {
        // Act
        List<String> textes = List.of(new Etape("  Saisir. ").texte(), new Consigne(" Garder chaud ").valeur(),
                new Precision(" en dés ").valeur());

        // Assert
        assertThat(textes).containsExactly("Saisir.", "Garder chaud", "en dés");
    }

    @Test
    void doitRefuserLesTextesVidesTropLongsOuAvecCaractereDeControle() {
        // Act
        List<List<ErreurChamp>> erreurs = List.of(erreurs(() -> new Etape(" ")), erreurs(() -> new Etape("e".repeat(1_001))), erreurs(() -> new Consigne("c".repeat(501))), erreurs(() -> new Precision("p\u0000")));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("etapes", "recette.etape.texte-invalide")), List.of(new ErreurChamp("etapes", "recette.etape.texte-invalide")), List.of(new ErreurChamp("consigneMaintien", "recette.consigne.invalide")), List.of(new ErreurChamp("ingredients", "recette.ingredient.precision-invalide")));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 21})
    void doitBornerLeNombreDUstensiles(int nombre) {
        // Act
        List<List<ErreurChamp>> erreurs = List.of(erreurs(() -> new UstensileService(RecetteFabrique.LOUCHE, nombre)));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("ustensiles", "recette.ustensile.nombre-invalide")));
    }

    @Test
    void doitBornerLesEtapes() {
        // Arrange
        List<Etape> etapes = Collections.nCopies(41, new Etape("Remuer."));

        // Act
        List<List<ErreurChamp>> erreurs = List.of(erreurs(() -> new Preparation(Cuisson.NON_PRECISEE, MaintienQualite.NON_PRECISE, etapes)));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("etapes", "recette.etapes.trop-nombreuses")));
    }

    @Test
    void doitBornerLesIngredientsEtLesUstensilesEtRefuserUnUstensileEnDouble() {
        // Arrange
        ContenuVersion base = RecetteFabrique.complet();
        List<Ingredient> ingredients = Collections.nCopies(61, base.ingredients().getFirst());
        List<UstensileService> doubles = List.of(new UstensileService(RecetteFabrique.LOUCHE, 1),
                new UstensileService(RecetteFabrique.LOUCHE, 2));
        List<UstensileService> onze = IntStream.range(0, 11)
                .mapToObj(rang -> new UstensileService(new UstensileId(new UUID(0, rang)), 1)).toList();

        // Act
        List<List<ErreurChamp>> erreurs = List.of(erreurs(() -> new ContenuVersion(base.portionnement(), base.preparation(), ingredients, List.of())), erreurs(() -> new ContenuVersion(base.portionnement(), base.preparation(), List.of(), onze)), erreurs(() -> new ContenuVersion(base.portionnement(), base.preparation(), List.of(), doubles)));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("ingredients", "recette.ingredients.trop-nombreux")), List.of(new ErreurChamp("ustensiles", "recette.ustensiles.trop-nombreux")), List.of(new ErreurChamp("ustensiles", "recette.ustensile.en-double")));
    }

    @Test
    void doitJugerCompletUnContenuAvecIngredientEtEtape() {
        // Arrange
        ContenuVersion complet = RecetteFabrique.complet();
        ContenuVersion sansEtape = new ContenuVersion(complet.portionnement(), new Preparation(Cuisson.NON_PRECISEE,
                MaintienQualite.NON_PRECISE, List.of()), complet.ingredients(), List.of());

        // Act
        List<Boolean> complets = List.of(complet.estComplet(), sansEtape.estComplet(),
                ContenuVersion.initial(new Portions(4)).estComplet());

        // Assert
        assertThat(complets).containsExactly(true, false, false);
    }

    @Test
    void doitPartirDUnContenuInitialSansPerteNiPortion() {
        // Act
        ContenuVersion initial = ContenuVersion.initial(new Portions(12));

        // Assert
        assertThat(initial.portionnement()).isEqualTo(new Portionnement(new Portions(12), Optional.empty(), Pertes.AUCUNE));
        assertThat(initial.preparation().cuisson()).isEqualTo(Cuisson.NON_PRECISEE);
        assertThat(initial.preparation().maintien()).isEqualTo(MaintienQualite.NON_PRECISE);
    }

    @Test
    void doitRetenirLaPresenceLaPlusForte() {
        // Act
        List<PresenceAllergene> presences = List.of(PresenceAllergene.TRACES.laPlusForte(PresenceAllergene.TRACES),
                PresenceAllergene.TRACES.laPlusForte(PresenceAllergene.CONTIENT),
                PresenceAllergene.CONTIENT.laPlusForte(PresenceAllergene.TRACES));

        // Assert
        assertThat(presences).containsExactly(PresenceAllergene.TRACES, PresenceAllergene.CONTIENT, PresenceAllergene.CONTIENT);
    }

    @Test
    void doitDeduireLEtatDeLaRecetteDeSesVersions() {
        // Act
        List<EtatRecette> etats = List.of(EtatRecette.de(Optional.empty(), Optional.of(1)), EtatRecette.de(Optional.of(1), Optional.empty()),
                EtatRecette.de(Optional.of(1), Optional.of(2)));

        // Assert
        assertThat(etats).containsExactly(EtatRecette.BROUILLON, EtatRecette.ACTIVE, EtatRecette.PROPOSEE);
    }

    @Test
    void doitCopierLesSourcesDUnAllergeneCalculeEtCoderLesPermissions() {
        // Arrange
        List<DenreeId> sources = new ArrayList<>(List.of(RecetteFabrique.LAIT));

        // Act
        AllergeneCalcule calcule = new AllergeneCalcule(new AllergeneId(UUID.randomUUID()), PresenceAllergene.CONTIENT, sources);

        // Assert
        assertThat(calcule.denrees()).isUnmodifiable().containsExactly(RecetteFabrique.LAIT);
        assertThat(PermissionRecette.APPROUVER.code()).isEqualTo("recette.approuver");
        assertThat(JalonsVersion.creeeLe(RecetteFabrique.INSTANT).activeeLe()).isEmpty();
    }

    private static List<ErreurChamp> erreurs(Supplier<?> fabrique) {
        try {
            fabrique.get();
        } catch (ValidationEchouee refus) {
            return refus.erreurs();
        }
        throw new AssertionError("ValidationEchouee attendue");
    }
}
