package ca.vinaitsolution.vinafoodservice.catalogue.domaine;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.BaseNutritive;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeProduitFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FormatArticle;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.NomDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PermissionCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.SourceValeurs;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.UniteNutritive;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ValeursNutritives;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Objets valeur du catalogue (VF-02, EF-29 et EF-30) : codes, textes, décimaux bornés, valeurs nutritives. */
class CatalogueValeursTest {

    private static final String CODE_41 = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";

    @Test
    void doitConserverLeCodeDeDenreeEnMajusculesSansEspaces() {
        // Act
        CodeDenree code = new CodeDenree("  pro-0001_a.b ");

        // Assert
        assertThat(code.valeur()).isEqualTo("PRO-0001_A.B");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"-PRO", "PRO 1", "PRO/1", CODE_41})
    void doitRefuserUnCodeDeDenreeMalForme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeDenree(code))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("code", "catalogue.denree.code-invalide"));
    }

    @Test
    void doitAdmettreUnCodeDeDenreeDeQuaranteCaracteres() {
        // Act
        CodeDenree code = new CodeDenree("A".repeat(40));

        // Assert
        assertThat(code.valeur()).hasSize(40);
    }

    @Test
    void doitRetirerLesEspacesDuNomDeDenree() {
        // Act
        NomDenree nom = new NomDenree("  Lait 2 %  ");

        // Assert
        assertThat(nom.valeur()).isEqualTo("Lait 2 %");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" L ", "x"})
    void doitRefuserUnNomDeDenreeTropCourt(String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomDenree(nom))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("nom", "catalogue.denree.nom-invalide"));
    }

    @Test
    void doitRefuserUnNomDeDenreeTropLong() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomDenree("n".repeat(151)));
    }

    @Test
    void doitAdmettreUnNomDeDenreeDeCentCinquanteCaracteres() {
        // Act
        NomDenree nom = new NomDenree("n".repeat(150));

        // Assert
        assertThat(nom.valeur()).hasSize(150);
    }

    @Test
    void doitConserverLaCasseDuCodeProduitDuFournisseur() {
        // Act
        CodeProduitFournisseur code = new CodeProduitFournisseur(" dn-44120 B/2 ");

        // Assert
        assertThat(code.valeur()).isEqualTo("dn-44120 B/2");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"-DN", "DN#1", CODE_41})
    void doitRefuserUnCodeProduitMalForme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeProduitFournisseur(code))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("codeProduit", "catalogue.article.code-invalide"));
    }

    @Test
    void doitRetirerLesEspacesDuFormat() {
        // Act
        FormatArticle format = new FormatArticle("  Caisse de 12 × 1 l ");

        // Assert
        assertThat(format.valeur()).isEqualTo("Caisse de 12 × 1 l");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "Caisse\u0007"})
    void doitRefuserUnFormatVideOuPortantUnCaractereDeControle(String format) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FormatArticle(format))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("format", "catalogue.article.format-invalide"));
    }

    @Test
    void doitRefuserUnFormatTropLong() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FormatArticle("f".repeat(101)));
    }

    @Test
    void doitRefuserUneSourceTropLongue() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SourceValeurs("s".repeat(201)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("source", "catalogue.nutrition.source-invalide"));
    }

    @Test
    void doitAdmettreUneSourceDeDeuxCentsCaracteres() {
        // Act
        SourceValeurs source = new SourceValeurs("s".repeat(200));

        // Assert
        assertThat(source.valeur()).hasSize(200);
    }

    @ParameterizedTest
    @CsvSource({"18.000, 18", "1E+1, 10", "0.000001, 0.000001", "1000000, 1000000", "2.50, 2.5"})
    void doitRendreLeFacteurSousFormeCanonique(String saisi, String attendu) {
        // Act
        FacteurConversion facteur = FacteurConversion.deConversion(new BigDecimal(saisi));

        // Assert
        assertThat(facteur.valeur().toPlainString()).isEqualTo(attendu);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-1", "1000000.000001", "0.0000001"})
    void doitRefuserUnFacteurDeConversionHorsBornes(BigDecimal facteur) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FacteurConversion.deConversion(facteur))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("conversions", "catalogue.conversion.facteur-invalide"));
    }

    @Test
    void doitNommerLeChampFacteurPourUnArticle() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FacteurConversion.dArticle(BigDecimal.ZERO))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("facteur", "catalogue.article.facteur-invalide"));
    }

    @Test
    void doitLireUnFacteurDArticleValide() {
        // Act
        FacteurConversion facteur = FacteurConversion.dArticle(new BigDecimal("18"));

        // Assert
        assertThat(facteur.valeur()).isEqualByComparingTo("18");
    }

    @Test
    void doitRefuserDeConstruireUnFacteurHorsBornes() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new FacteurConversion(BigDecimal.ZERO));
    }

    @Test
    void doitRendreLaQuantiteSousFormeCanonique() {
        // Act
        Quantite quantite = new Quantite(new BigDecimal("250.00"), CatalogueFabrique.unite());

        // Assert
        assertThat(quantite.valeur().toPlainString()).isEqualTo("250");
    }

    @Test
    void doitIgnorerLaPortionPourUneBaseDeCentGrammes() {
        // Act
        ValeursNutritives valeurs = new ValeursNutritives(BaseNutritive.CENT_GRAMMES,
                Optional.of(new Quantite(BigDecimal.TEN, CatalogueFabrique.unite())), Map.of(), Optional.empty());

        // Assert
        assertThat(valeurs.portion()).isEmpty();
    }

    @Test
    void doitConserverLaPortionDUneBaseParPortion() {
        // Arrange
        Quantite portion = new Quantite(new BigDecimal("250"), CatalogueFabrique.unite());

        // Act
        ValeursNutritives valeurs = new ValeursNutritives(BaseNutritive.PORTION, Optional.of(portion), Map.of(), Optional.empty());

        // Assert
        assertThat(valeurs.portion()).contains(portion);
    }

    @Test
    void doitExigerUnePortionPourUneBaseParPortion() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new ValeursNutritives(BaseNutritive.PORTION, Optional.empty(), Map.of(), Optional.empty()))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("portion", ValeursNutritives.PORTION_REQUISE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "100000.001", "0.0001"})
    void doitRefuserUnePortionHorsBornes(BigDecimal valeur) {
        // Arrange
        Optional<Quantite> portion = Optional.of(new Quantite(valeur, CatalogueFabrique.unite()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new ValeursNutritives(BaseNutritive.PORTION, portion, Map.of(), Optional.empty()))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("portion", ValeursNutritives.PORTION_INVALIDE));
    }

    @Test
    void doitAdmettreUneQuantiteNulleEtLaRendreCanonique() {
        // Act
        ValeursNutritives valeurs = new ValeursNutritives(BaseNutritive.CENT_GRAMMES, Optional.empty(),
                Map.of(Nutriment.LIPIDES_TRANS, new BigDecimal("0.000"), Nutriment.ENERGIE, new BigDecimal("120.50")), Optional.empty());

        // Assert
        assertThat(valeurs.quantites()).containsExactlyInAnyOrderEntriesOf(
                Map.of(Nutriment.LIPIDES_TRANS, BigDecimal.ZERO, Nutriment.ENERGIE, new BigDecimal("120.5")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.1", "100000.001", "1.0001"})
    void doitRefuserUneQuantiteDeNutrimentHorsBornes(BigDecimal quantite) {
        // Arrange
        Map<Nutriment, BigDecimal> quantites = Map.of(Nutriment.SODIUM, quantite);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new ValeursNutritives(BaseNutritive.CENT_GRAMMES, Optional.empty(), quantites, Optional.empty()))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("nutriments", ValeursNutritives.QUANTITE_INVALIDE));
    }

    @Test
    void doitLireUnNutrimentEtSonUnite() {
        // Act
        Nutriment sodium = Nutriment.lire("SODIUM");

        // Assert
        assertThat(sodium.unite()).isEqualTo(UniteNutritive.MG);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "sodium")
    void doitRefuserUnNutrimentInconnu(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> Nutriment.lire(texte))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("nutriments", "catalogue.nutrition.nutriment-inconnu"));
    }

    @Test
    void doitLireUnePresenceDAllergene() {
        // Act
        PresenceAllergene presence = PresenceAllergene.lire("TRACES");

        // Assert
        assertThat(presence).isEqualTo(PresenceAllergene.TRACES);
    }

    @Test
    void doitRefuserUnePresenceInconnue() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> PresenceAllergene.lire("PEUT_CONTENIR"))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("allergenes", "catalogue.allergene.presence-invalide"));
    }

    @Test
    void doitLireUneBaseNutritive() {
        // Act
        BaseNutritive base = BaseNutritive.lire("PORTION");

        // Assert
        assertThat(base).isEqualTo(BaseNutritive.PORTION);
    }

    @Test
    void doitRefuserUneBaseInconnue() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> BaseNutritive.lire(null))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("base", "catalogue.nutrition.base-invalide"));
    }

    @Test
    void doitPublierLesCodesDesPermissionsDuCatalogue() {
        // Act
        String[] codes = {PermissionCatalogue.LIRE.code(), PermissionCatalogue.ECRIRE.code()};

        // Assert
        assertThat(codes).containsExactly("catalogue.lire", "catalogue.ecrire");
    }
}
