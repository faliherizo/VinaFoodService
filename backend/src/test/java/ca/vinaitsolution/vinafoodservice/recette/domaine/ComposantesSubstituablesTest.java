package ca.vinaitsolution.vinafoodservice.recette.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Precision;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitut;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitutions;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Composantes substituables d'une recette (VF-05, EF-02) : substituts bornés et distincts, choix, contenu effectif, gabarit. */
class ComposantesSubstituablesTest {

    private static final Quantite KILO = new Quantite(BigDecimal.ONE, RecetteFabrique.KG);

    @Test
    void doitTenirUnIngredientSansSubstitutPourUneDenreeFixe() {
        // Act
        Ingredient fixe = new Ingredient(RecetteFabrique.POULET, KILO, Optional.empty());

        // Assert
        assertThat(fixe.estSubstituable()).isFalse();
        assertThat(fixe.substituts()).isEmpty();
    }

    @Test
    void doitAdmettreDixSubstituts() {
        // Arrange
        List<Substitut> dix = substituts(Ingredient.SUBSTITUTS_MAX);

        // Act
        Ingredient composante = new Ingredient(RecetteFabrique.POULET, KILO, Optional.empty(), dix);

        // Assert
        assertThat(composante.estSubstituable()).isTrue();
        assertThat(composante.substituts()).hasSize(10);
    }

    @Test
    void doitRefuserUnOnziemeSubstitut() {
        // Arrange
        List<Substitut> onze = substituts(Ingredient.SUBSTITUTS_MAX + 1);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new Ingredient(RecetteFabrique.POULET, KILO, Optional.empty(), onze))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("ingredients", "recette.substituts.trop-nombreux"));
    }

    @Test
    void doitRefuserUnSubstitutQuiEstLaDenreePrevue() {
        // Arrange
        List<Substitut> elleMeme = List.of(new Substitut(RecetteFabrique.POULET, KILO));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new Ingredient(RecetteFabrique.POULET, KILO, Optional.empty(), elleMeme))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("ingredients", "recette.substitut.en-double"));
    }

    @Test
    void doitRefuserDeuxFoisLeMemeSubstitut() {
        // Arrange
        List<Substitut> doublon = List.of(new Substitut(RecetteFabrique.TOFU, KILO), new Substitut(RecetteFabrique.TOFU, KILO));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new Ingredient(RecetteFabrique.POULET, KILO, Optional.empty(), doublon))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("ingredients", "recette.substitut.en-double"));
    }

    @Test
    void doitGarderLaLigneQuandLaDenreePrevueEstChoisie() {
        // Arrange
        Ingredient proteine = RecetteFabrique.gabarit().ingredients().getFirst();

        // Act
        Ingredient effectif = proteine.substituer(RecetteFabrique.POULET);

        // Assert
        assertThat(effectif).isSameAs(proteine);
    }

    @Test
    void doitPrendreLaDenreeEtLaQuantiteDuSubstitutEnGardantLaPrecision() {
        // Arrange
        Ingredient proteine = RecetteFabrique.gabarit().ingredients().getFirst();

        // Act
        Ingredient effectif = proteine.substituer(RecetteFabrique.TOFU);

        // Assert
        assertThat(effectif).isEqualTo(new Ingredient(RecetteFabrique.TOFU, new Quantite(new BigDecimal("1.2"), RecetteFabrique.KG),
                Optional.of(new Precision("en cubes"))));
    }

    @Test
    void doitRefuserUneDenreeQuiNEstPasPrevueALaLigne() {
        // Arrange
        Ingredient proteine = RecetteFabrique.gabarit().ingredients().getFirst();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> proteine.substituer(RecetteFabrique.FARINE))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("substitution", "recette.substitution.non-prevue"));
    }

    @Test
    void doitReconnaitreUnGabaritAUneComposanteSubstituable() {
        // Act
        boolean gabarit = RecetteFabrique.gabarit().estGabarit();

        // Assert
        assertThat(gabarit).isTrue();
    }

    @Test
    void doitNePasTenirPourGabaritUneRecetteSansSubstitut() {
        // Act
        boolean gabarit = RecetteFabrique.complet().estGabarit();

        // Assert
        assertThat(gabarit).isFalse();
    }

    @Test
    void doitRemplacerLaSeuleComposanteChoisieSansChangerLeResteDuContenu() {
        // Arrange
        ContenuVersion gabarit = RecetteFabrique.gabarit();

        // Act
        ContenuVersion effectif = gabarit.substituer(new Substitutions(Map.of(1, RecetteFabrique.DINDE)));

        // Assert
        assertThat(effectif.ingredients()).extracting(Ingredient::denree)
                .containsExactly(RecetteFabrique.DINDE, RecetteFabrique.LAIT, RecetteFabrique.FARINE);
        assertThat(effectif.ingredients().subList(1, 3)).isEqualTo(gabarit.ingredients().subList(1, 3));
        assertThat(effectif.portionnement()).isEqualTo(gabarit.portionnement());
        assertThat(effectif.preparation()).isEqualTo(gabarit.preparation());
        assertThat(effectif.ustensiles()).isEqualTo(gabarit.ustensiles());
    }

    @Test
    void doitRendreLeContenuPrevuSansSubstitution() {
        // Arrange
        ContenuVersion gabarit = RecetteFabrique.gabarit();

        // Act
        ContenuVersion effectif = gabarit.substituer(Substitutions.AUCUNE);

        // Assert
        assertThat(effectif).isEqualTo(gabarit);
    }

    @Test
    void doitRefuserUnRangAuDelaDesIngredients() {
        // Arrange
        ContenuVersion gabarit = RecetteFabrique.gabarit();
        Substitutions quatrieme = new Substitutions(Map.of(4, RecetteFabrique.TOFU));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gabarit.substituer(quatrieme))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("substitution", "recette.substitution.rang-invalide"));
    }

    @Test
    void doitRefuserUnSubstitutChoisiAUneLigneFixe() {
        // Arrange
        ContenuVersion gabarit = RecetteFabrique.gabarit();
        Substitutions surLeLait = new Substitutions(Map.of(2, RecetteFabrique.TOFU));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gabarit.substituer(surLeLait))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("substitution", "recette.substitution.non-prevue"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 61})
    void doitRefuserUnRangHorsDesBornesDUneRecette(int rang) {
        // Arrange
        Map<Integer, DenreeId> choix = Map.of(rang, RecetteFabrique.TOFU);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Substitutions(choix))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("substitution", "recette.substitution.rang-invalide"));
    }

    @Test
    void doitLireLeChoixDUnRang() {
        // Act
        Substitutions choix = new Substitutions(Map.of(1, RecetteFabrique.TOFU, 60, RecetteFabrique.DINDE));

        // Assert
        assertThat(choix.pour(1)).contains(RecetteFabrique.TOFU);
        assertThat(choix.pour(60)).contains(RecetteFabrique.DINDE);
        assertThat(choix.pour(2)).isEmpty();
        assertThat(choix.estVide()).isFalse();
    }

    @Test
    void doitTenirAucuneSubstitutionPourVide() {
        // Act
        boolean vide = Substitutions.AUCUNE.estVide();

        // Assert
        assertThat(vide).isTrue();
    }

    @Test
    void doitExigerUneDenreeAuSubstitut() {
        // Act & Assert
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new Substitut(null, KILO));
    }

    @Test
    void doitExigerUneQuantiteAuSubstitut() {
        // Act & Assert
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new Substitut(RecetteFabrique.TOFU, null));
    }

    private static List<Substitut> substituts(int nombre) {
        return IntStream.range(0, nombre).mapToObj(rang -> new Substitut(new DenreeId(new UUID(7L, rang)), KILO)).toList();
    }

    @Test
    void doitAdmettreUnSubstitutDeclareEtLaDenreePrevue() {
        // Arrange
        ContenuVersion gabarit = RecetteFabrique.gabarit();
        Substitutions choix = new Substitutions(Map.of(1, RecetteFabrique.TOFU, 2, gabarit.ingredients().get(1).denree()));

        // Act
        boolean admis = gabarit.admet(choix);

        // Assert
        assertThat(admis).isTrue();
    }

    @Test
    void doitNePasAdmettreUneDenreeQuiNEstPasPrevueAuRang() {
        // Arrange
        Substitutions choix = new Substitutions(Map.of(1, RecetteFabrique.FARINE));

        // Act
        boolean admis = RecetteFabrique.gabarit().admet(choix);

        // Assert
        assertThat(admis).isFalse();
    }

    @Test
    void doitNePasAdmettreUnRangAbsentDeLaVersion() {
        // Arrange
        Substitutions choix = new Substitutions(Map.of(59, RecetteFabrique.TOFU));

        // Act
        boolean admis = RecetteFabrique.gabarit().admet(choix);

        // Assert
        assertThat(admis).isFalse();
    }
}
