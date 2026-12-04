package ca.vinaitsolution.vinafoodservice.tarification.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.EtatContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.MotifRejet;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.NumeroContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PeriodeContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Tolerance;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Objets valeur de la tarification (VF-03) : montant, motif, numéro, période, seuil, tolérance, statuts et permissions. */
class TarificationValeursTest {

    private static final LocalDate DEBUT = LocalDate.of(2026, 1, 1);
    private static final LocalDate FIN = LocalDate.of(2026, 12, 31);

    @ParameterizedTest
    @CsvSource({"12.5, 12.5000", "0.0001, 0.0001", "1000000, 1000000.0000", "1E+2, 100.0000", "3.10000, 3.1000"})
    void doitConserverUnMontantAQuatreDecimales(BigDecimal saisi, String attendu) {
        // Act
        Montant montant = new Montant(saisi);

        // Assert
        assertThat(montant.valeur()).hasToString(attendu);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-1", "1000000.0001", "1.00001"})
    void doitRefuserUnMontantHorsBornes(BigDecimal saisi) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Montant(saisi))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("prix", "tarification.prix.invalide"));
    }

    @ParameterizedTest
    @CsvSource({"'12,5', 12.5000", "'4.1234', 4.1234", "'1000000', 1000000.0000", "'0,0001', 0.0001"})
    void doitLireUnMontantEcritAvecPointOuVirgule(String saisi, String attendu) {
        // Act
        Optional<Montant> montant = Montant.lire(saisi);

        // Assert
        assertThat(montant).get().extracting(m -> m.valeur().toPlainString()).isEqualTo(attendu);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "-1", "1.12345", "12 345", "1000000.0001", "0", "0,0000", "12345678", "=1", ".5"})
    void doitNeRienLireDUnMontantIllisibleOuHorsBornes(String saisi) {
        // Act
        Optional<Montant> montant = Montant.lire(saisi);

        // Assert
        assertThat(montant).isEmpty();
    }

    @Test
    void doitRetirerLesEspacesDeBordDuMotif() {
        // Act
        MotifRejet motif = new MotifRejet("  Prix non négocié  ");

        // Assert
        assertThat(motif.valeur()).isEqualTo("Prix non négocié");
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 200})
    void doitAdmettreUnMotifAuxBornes(int longueur) {
        // Act
        MotifRejet motif = new MotifRejet("m".repeat(longueur));

        // Assert
        assertThat(motif.valeur()).hasSize(longueur);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ab", "  ab  ", "          "})
    void doitRefuserUnMotifTropCourt(String motif) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifRejet(motif))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("motif", "tarification.ligne.motif-invalide"));
    }

    @Test
    void doitRefuserUnMotifDePlusDeDeuxCentsCaracteres() {
        // Arrange
        String motif = "m".repeat(201);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifRejet(motif))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("motif", "tarification.ligne.motif-invalide"));
    }

    @ParameterizedTest
    @CsvSource({"' ca-2026-014 ', CA-2026-014", "a, A", "'9/b.c_d', 9/B.C_D"})
    void doitConserverLeNumeroDeContratEnMajusculesSansEspaces(String saisi, String attendu) {
        // Act
        NumeroContrat numero = new NumeroContrat(saisi);

        // Assert
        assertThat(numero.valeur()).isEqualTo(attendu);
    }

    @Test
    void doitAdmettreUnNumeroDeContratDeQuaranteCaracteres() {
        // Act
        NumeroContrat numero = new NumeroContrat("A".repeat(40));

        // Assert
        assertThat(numero.valeur()).hasSize(40);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"-CA", "CA 1", "CA#1", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"})
    void doitRefuserUnNumeroDeContratMalForme(String numero) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NumeroContrat(numero))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("numero", "tarification.contrat.numero-invalide"));
    }

    @Test
    void doitAdmettreUnePeriodeDUnSeulJour() {
        // Act
        PeriodeContrat periode = new PeriodeContrat(DEBUT, DEBUT);

        // Assert
        assertThat(periode).extracting(PeriodeContrat::debut, PeriodeContrat::fin).containsExactly(DEBUT, DEBUT);
    }

    @Test
    void doitRefuserUnePeriodeDontLaFinPrecedeLeDebut() {
        // Arrange
        LocalDate veille = DEBUT.minusDays(1);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new PeriodeContrat(DEBUT, veille))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fin", "tarification.contrat.periode-invalide"));
    }

    @ParameterizedTest
    @CsvSource({"2025-12-31, A_VENIR", "2026-01-01, EN_VIGUEUR", "2026-06-15, EN_VIGUEUR", "2026-12-31, EN_VIGUEUR",
            "2027-01-01, ECHU"})
    void doitEvaluerLEtatDuContratAuJour(LocalDate jour, EtatContrat attendu) {
        // Arrange
        PeriodeContrat periode = new PeriodeContrat(DEBUT, FIN);

        // Act
        EtatContrat etat = periode.etat(jour);

        // Assert
        assertThat(etat).isEqualTo(attendu);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 25, 1000})
    void doitAdmettreUnSeuilDeUnAMillePourCent(int pourcentage) {
        // Act
        SeuilVariation seuil = new SeuilVariation(pourcentage);

        // Assert
        assertThat(seuil.pourcentage()).isEqualTo(pourcentage);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -5, 1001})
    void doitRefuserUnSeuilHorsBornes(int pourcentage) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SeuilVariation(pourcentage))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("seuilVariation", "tarification.parametres.seuil-invalide"));
    }

    @Test
    void doitFixerLeSeuilParDefautAVingtCinqPourCent() {
        // Act
        int pourcentage = SeuilVariation.PAR_DEFAUT.pourcentage();

        // Assert
        assertThat(pourcentage).isEqualTo(25);
    }

    @ParameterizedTest
    @CsvSource({"0, 0.00", "2.5, 2.50", "100, 100.00", "99.99, 99.99", "5.000, 5.00"})
    void doitConserverLaToleranceADeuxDecimales(BigDecimal saisie, String attendu) {
        // Act
        Tolerance tolerance = new Tolerance(saisie);

        // Assert
        assertThat(tolerance.pourcentage()).hasToString(attendu);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-0.01", "100.01", "1.234"})
    void doitRefuserUneToleranceHorsBornes(BigDecimal saisie) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Tolerance(saisie))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("tolerance", "tarification.prix-convenu.tolerance-invalide"));
    }

    @ParameterizedTest
    @EnumSource(value = StatutLigne.class, names = {"APPLIQUEE", "ACCEPTEE"})
    void doitAjouterLePrixDUneLigneAppliqueeOuAcceptee(StatutLigne statut) {
        // Act
        boolean ajoute = statut.ajouteSonPrix();

        // Assert
        assertThat(ajoute).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = StatutLigne.class, names = {"EN_QUARANTAINE", "REJETEE", "EN_ERREUR"})
    void doitNAjouterAucunPrixPourLesAutresStatuts(StatutLigne statut) {
        // Act
        boolean ajoute = statut.ajouteSonPrix();

        // Assert
        assertThat(ajoute).isFalse();
    }

    @Test
    void doitCoderLesPermissionsDuModule() {
        // Act
        var codes = Arrays.stream(PermissionTarification.values()).map(PermissionTarification::code).toList();

        // Assert
        assertThat(codes).containsExactly("tarification.lire", "tarification.charger", "tarification.ecrire");
    }
}
