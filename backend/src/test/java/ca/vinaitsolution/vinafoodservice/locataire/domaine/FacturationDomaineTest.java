package ca.vinaitsolution.vinafoodservice.locataire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Prefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Taxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.PrefactureFigee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.service.CalculPrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CompositionOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DetailPrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.LignePrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.LigneTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.NomOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.QuotaLicences;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TarifOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Taux;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeAppliquee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TypeLigne;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.FacturationFabrique;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.OffreFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Préfacturation (MT-10 c) : montants, taux, période, tarif, taxes, calcul et immuabilité d'une préfacture validée. */
class FacturationDomaineTest {

    private static final CodeModule SURVEILLANCE = new CodeModule("surveillance");
    private static final CodeModule ALERTE = new CodeModule("alerte");
    private static final CodeModule ECLOSION = new CodeModule("eclosion");
    private static final TaxeAppliquee TPS = new TaxeAppliquee("TPS", "TPS", new Taux(new BigDecimal("5")));
    private static final TaxeAppliquee TVQ = new TaxeAppliquee("TVQ", "TVQ", new Taux(new BigDecimal("9.975")));

    private static Montant montant(String valeur) {
        return new Montant(new BigDecimal(valeur));
    }

    private static Offre offreTarifee() {
        Offre offre = new Offre(OffreFabrique.offre("essentielle", Optional.empty()).id(), OffreFabrique.offre("essentielle",
                Optional.empty()).code(), new DefinitionOffre(new NomOffre("Essentielle"),
                new CompositionOffre(Set.of(SURVEILLANCE), Set.of(ALERTE, ECLOSION)), new QuotaLicences(10, Optional.empty())));
        offre.tarifer(new TarifOffre(montant("1000"), montant("12.50"), Map.of(ALERTE, montant("199.99"))));
        return offre;
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-1", "10.001"})
    void doitRefuserUnMontantSaisiNegatifOuAuDelaDuCent(BigDecimal valeur) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> Montant.saisi(valeur, "abonnement"))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("abonnement", "locataire.tarif.montant-invalide")));
    }

    @Test
    void doitArrondirAuCent() {
        // Act
        Montant saisi = Montant.saisi(new BigDecimal("10.5"), "abonnement");

        // Assert
        assertThat(saisi.valeur()).isEqualByComparingTo("10.50").hasScaleOf(2);
    }

    @Test
    void doitRefuserDeConstruireUnMontantNegatif() {
        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new Montant(new BigDecimal("-0.01")));
    }

    @ParameterizedTest
    @CsvSource({"1000.00, 5, 50.00", "1000.00, 9.975, 99.75", "0.10, 9.975, 0.01", "0.05, 9.975, 0.00", "12.30, 0, 0.00"})
    void doitCalculerLaPartAuTauxArrondieAuDemiCentSuperieur(String base, String taux, String attendu) {
        // Act
        Montant part = montant(base).auTaux(new Taux(new BigDecimal(taux)));

        // Assert
        assertThat(part).isEqualTo(montant(attendu));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.001", "100.001", "9.9751"})
    void doitRefuserUnTauxHorsBornesOuTropPrecis(String taux) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Taux(new BigDecimal(taux)))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("taux", "locataire.taxe.taux-invalide")));
    }

    @Test
    void doitRefuserUnTauxAbsent() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> Taux.saisi(null));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"2026-13", "2026-1", "novembre"})
    void doitRefuserUnePeriodeMalFormee(String periode) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> Periode.saisie(periode))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("periode", "locataire.prefacture.periode-invalide")));
    }

    @Test
    void doitLireUnePeriodeBienFormee() {
        // Act
        Periode periode = Periode.saisie("2026-11");

        // Assert
        assertThat(periode.valeur()).isEqualTo("2026-11");
    }

    @Test
    void doitRefuserLePrixDUnModuleQuiNEstPasOptionnel() {
        // Arrange
        Offre offre = offreTarifee();
        TarifOffre tarif = new TarifOffre(montant("1"), montant("1"), Map.of(SURVEILLANCE, montant("5")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> offre.tarifer(tarif)).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("prixModules", "locataire.tarif.module-non-optionnel")));
    }

    @Test
    void doitRetirerLePrixDUnModuleQuiCesseDEtreOptionnel() {
        // Arrange
        Offre offre = offreTarifee();

        // Act
        offre.modifier(new DefinitionOffre(new NomOffre("Essentielle"), new CompositionOffre(Set.of(SURVEILLANCE), Set.of(ECLOSION)),
                new QuotaLicences(10, Optional.empty())), false);

        // Assert
        assertThat(offre.tarif().modules()).isEmpty();
        assertThat(offre.tarif().prixDe(ALERTE)).isEqualTo(Montant.ZERO);
    }

    @ParameterizedTest
    @CsvSource(value = {"x, 0, locataire.taxe.libelle-invalide, libelle", "TPS, -1, locataire.taxe.ordre-invalide, ordre",
        "TPS, 1000, locataire.taxe.ordre-invalide, ordre"})
    void doitRefuserUnLibelleOuUnRangInvalide(String libelle, int ordre, String code, String champ) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new DefinitionTaxe(libelle, new Taux(BigDecimal.ONE), ordre, true))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp(champ, code)));
    }

    @Test
    void doitRefuserUnLibelleAbsent() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new DefinitionTaxe(null, new Taux(BigDecimal.ONE), 0, true))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("libelle", "locataire.taxe.libelle-invalide")));
    }

    @Test
    void doitRefuserUnLibelleTropLong() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new DefinitionTaxe("x".repeat(101), new Taux(BigDecimal.ONE), 0, true));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"T", "TPS QC", "TAXE-DE-VENTE-QUEBEC1"})
    void doitRefuserUnCodeDeTaxeMalForme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeTaxe(code));
    }

    @Test
    void doitModifierUneTaxeEtLAppliquerSousSonCode() {
        // Arrange
        Taxe taxe = new Taxe(new TaxeId(UUID.randomUUID()), new CodeTaxe("TVQ"), new DefinitionTaxe("TVQ", new Taux(BigDecimal.TEN), 2, true));

        // Act
        taxe.modifier(new DefinitionTaxe("  Taxe de vente du Québec ", new Taux(new BigDecimal("9.975")), 2, true));

        // Assert
        assertThat(taxe.appliquee()).isEqualTo(new TaxeAppliquee("TVQ", "Taxe de vente du Québec", new Taux(new BigDecimal("9.975"))));
    }

    @Test
    void doitCalculerAbonnementLicencesEnSusModulesActifsEtTaxes() {
        // Arrange
        CalculPrefacture.Releve releve = new CalculPrefacture.Releve(offreTarifee(), 13, Set.of(SURVEILLANCE, ALERTE, ECLOSION));

        // Act
        DetailPrefacture detail = CalculPrefacture.calculer(releve, List.of(TPS, TVQ));

        // Assert
        assertThat(detail.lignes()).containsExactly(
                new LignePrefacture(TypeLigne.ABONNEMENT, "essentielle", 1, montant("1000"), montant("1000")),
                new LignePrefacture(TypeLigne.LICENCES_EN_SUS, "essentielle", 3, montant("12.50"), montant("37.50")),
                new LignePrefacture(TypeLigne.MODULE_OPTIONNEL, "alerte", 1, montant("199.99"), montant("199.99")),
                new LignePrefacture(TypeLigne.MODULE_OPTIONNEL, "eclosion", 1, Montant.ZERO, Montant.ZERO));
        assertThat(detail.sousTotal()).isEqualTo(montant("1237.49"));
        assertThat(detail.taxes()).containsExactly(new LigneTaxe(TPS, montant("61.87")), new LigneTaxe(TVQ, montant("123.44")));
        assertThat(detail.total()).isEqualTo(montant("1422.80"));
    }

    @Test
    void doitOmettreLesLicencesSousLeQuotaEtLesModulesOptionnelsInactifs() {
        // Arrange
        CalculPrefacture.Releve releve = new CalculPrefacture.Releve(offreTarifee(), 10, Set.of(SURVEILLANCE));

        // Act
        DetailPrefacture detail = CalculPrefacture.calculer(releve, List.of());

        // Assert
        assertThat(detail.lignes()).extracting(LignePrefacture::type).containsExactly(TypeLigne.ABONNEMENT);
        assertThat(detail.total()).isEqualTo(montant("1000"));
    }

    @Test
    void doitRecalculerUnBrouillonPuisLeValider() {
        // Arrange
        Prefacture prefacture = FacturationFabrique.brouillon(UUID.randomUUID(), FacturationFabrique.NOVEMBRE);
        DetailPrefacture vide = new DetailPrefacture(List.of(), List.of());
        prefacture.recalculer(vide);

        // Act
        prefacture.valider("operatrice", Instant.EPOCH);

        // Assert
        assertThat(prefacture.estValidee()).isTrue();
        assertThat(prefacture.detail()).isEqualTo(vide);
        assertThat(prefacture.validation()).get().extracting(validation -> validation.par()).isEqualTo("operatrice");
    }

    @Test
    void doitRefuserDeRevaliderUnePrefacture() {
        // Arrange
        Prefacture prefacture = FacturationFabrique.brouillon(UUID.randomUUID(), FacturationFabrique.NOVEMBRE);
        prefacture.valider("operatrice", Instant.EPOCH);

        // Act & Assert
        assertThatExceptionOfType(PrefactureFigee.class).isThrownBy(() -> prefacture.valider("autre", Instant.EPOCH));
    }

    @Test
    void doitRefuserDeRecalculerUnePrefactureValidee() {
        // Arrange
        Prefacture prefacture = FacturationFabrique.brouillon(UUID.randomUUID(), FacturationFabrique.NOVEMBRE);
        prefacture.valider("operatrice", Instant.EPOCH);
        DetailPrefacture vide = new DetailPrefacture(List.of(), List.of());

        // Act & Assert
        assertThatExceptionOfType(PrefactureFigee.class).isThrownBy(() -> prefacture.recalculer(vide));
    }
}
