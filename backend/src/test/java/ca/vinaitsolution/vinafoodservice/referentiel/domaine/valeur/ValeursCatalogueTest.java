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
    @ValueSource(strings = {"pathogene", "type-installation", "a", "0123456789012345678901234567890123456789"})
    void doitAccepterUnCodeDeCatalogueConforme(String code) {
        // Act
        CodeCatalogue valeur = new CodeCatalogue(code);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"Pathogene", "-pathogene", "type installation", "01234567890123456789012345678901234567890"})
    void doitRefuserUnCodeDeCatalogueNonConforme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeCatalogue(code))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("code", CodeCatalogue.INVALIDE));
    }

    @Test
    void doitRapporterUnCodeDeCatalogueNonConformeSurLeChampDeLaDemande() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> CodeCatalogue.duChamp("catalogue", "Pathogène"))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("catalogue", CodeCatalogue.INVALIDE));
    }

    @Test
    void doitAccepterUnCodeDeCatalogueConformeDuChampDeLaDemande() {
        // Act
        CodeCatalogue code = CodeCatalogue.duChamp("catalogue", "pathogene");

        // Assert
        assertThat(code).isEqualTo(new CodeCatalogue("pathogene"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"SARM", "C.DIFF", "ERV_VANA", "A-1", "Z"})
    void doitAccepterUnCodeDeValeurConforme(String code) {
        // Act
        CodeValeur valeur = new CodeValeur(code);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"sarm", ".SARM", "SA RM", "A12345678901234567890123456789012345678901"})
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
    @ValueSource(strings = {"SIL-P", "ECLINIBASE", "RENAL_INSIGHT"})
    void doitAccepterUnSystemeSourceConforme(String systeme) {
        // Act
        SystemeSource valeur = new SystemeSource(systeme);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(systeme);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"sil-p", "-SILP", "SIL P", "A123456789012345678901234567890"})
    void doitRefuserUnSystemeSourceNonConforme(String systeme) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SystemeSource(systeme))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("systemeSource", SystemeSource.INVALIDE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"MRSA", "x", "94309-2", "Staph aureus R-meti", "260373001"})
    void doitConserverLeCodeSourceALIdentique(String code) {
        // Act
        CodeSource valeur = new CodeSource(code);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" MRSA", "MRSA ", "MR\tSA", "éphémère"})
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
