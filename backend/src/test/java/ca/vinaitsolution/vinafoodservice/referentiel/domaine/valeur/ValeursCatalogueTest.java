package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class ValeursCatalogueTest {

    private static final LocalDate DEBUT = LocalDate.parse("2026-01-01");

    @ParameterizedTest
    @ValueSource(strings = {"allergene", "type-installation", "a", "0123456789012345678901234567890123456789"})
    void doitAccepterUnCodeDeCatalogueConforme(String code) {
        // Act
        CodeCatalogue valeur = new CodeCatalogue(code);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"Allergene", "-allergene", "type installation", "01234567890123456789012345678901234567890"})
    void doitRefuserUnCodeDeCatalogueNonConforme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeCatalogue(code))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("code", CodeCatalogue.INVALIDE));
    }

    @Test
    void doitRapporterUnCodeDeCatalogueNonConformeSurLeChampDeLaDemande() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> CodeCatalogue.duChamp("catalogue", "Allergène"))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("catalogue", CodeCatalogue.INVALIDE));
    }

    @Test
    void doitAccepterUnCodeDeCatalogueConformeDuChampDeLaDemande() {
        // Act
        CodeCatalogue code = CodeCatalogue.duChamp("catalogue", "allergene");

        // Assert
        assertThat(code).isEqualTo(new CodeCatalogue("allergene"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"SESAME", "BLE.ENTIER", "GLUTEN_BLE", "A-1", "Z"})
    void doitAccepterUnCodeDeValeurConforme(String code) {
        // Act
        CodeValeur valeur = new CodeValeur(code);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"sesame", ".SESAME", "SE SAME", "A12345678901234567890123456789012345678901"})
    void doitRefuserUnCodeDeValeurNonConforme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeValeur(code))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("code", CodeValeur.INVALIDE));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 9_999})
    void doitAccepterUnOrdreBorne(int ordre) {
        // Act
        OrdreAffichage valeur = new OrdreAffichage(ordre);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(ordre);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 10_000})
    void doitRefuserUnOrdreHorsBornes(int ordre) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new OrdreAffichage(ordre))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("ordre", OrdreAffichage.INVALIDE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"FOURN-A", "COMPTA", "FOURN_B"})
    void doitAccepterUnSystemeSourceConforme(String systeme) {
        // Act
        SystemeSource valeur = new SystemeSource(systeme);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(systeme);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"fourn-a", "-FOURNA", "FOURN A", "A123456789012345678901234567890"})
    void doitRefuserUnSystemeSourceNonConforme(String systeme) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SystemeSource(systeme))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("systemeSource", SystemeSource.INVALIDE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"SES-1", "x", "06289-1", "Sesame grille 1 kg", "062891001"})
    void doitConserverLeCodeSourceALIdentique(String code) {
        // Act
        CodeSource valeur = new CodeSource(code);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" SES-1", "SES-1 ", "SES\t-1", "éphémère"})
    void doitRefuserUnCodeSourceNonImprimable(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeSource(code))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("codeSource", CodeSource.INVALIDE));
    }

    @Test
    void doitRefuserUnCodeSourceDePlusDeCentCaracteres() {
        // Arrange
        String code = "A".repeat(101);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeSource(code));
    }

    @ParameterizedTest
    @CsvSource({"2025-12-31, false", "2026-01-01, true", "2026-06-30, true"})
    void doitEtreEnVigueurDesSonDebutTantQuElleEstOuverte(LocalDate jour, boolean attendu) {
        // Arrange
        PeriodeEffet periode = PeriodeEffet.ouverteLe(DEBUT);

        // Act
        boolean enVigueur = periode.estEnVigueurLe(jour);

        // Assert
        assertThat(enVigueur).isEqualTo(attendu);
    }

    @ParameterizedTest
    @CsvSource({"2026-05-31, true", "2026-06-01, false"})
    void doitCesserDEtreEnVigueurLeJourDeSaFin(LocalDate jour, boolean attendu) {
        // Arrange
        PeriodeEffet periode = PeriodeEffet.ouverteLe(DEBUT).closeLe(LocalDate.parse("2026-06-01"));

        // Act
        boolean enVigueur = periode.estEnVigueurLe(jour);

        // Assert
        assertThat(enVigueur).isEqualTo(attendu);
    }

    @Test
    void doitConserverLeDebutEnSeFermant() {
        // Act
        PeriodeEffet periode = PeriodeEffet.ouverteLe(DEBUT).closeLe(LocalDate.parse("2026-06-01"));

        // Assert
        assertThat(periode).isEqualTo(new PeriodeEffet(DEBUT, Optional.of(LocalDate.parse("2026-06-01"))));
        assertThat(periode.estClose()).isTrue();
    }
}
