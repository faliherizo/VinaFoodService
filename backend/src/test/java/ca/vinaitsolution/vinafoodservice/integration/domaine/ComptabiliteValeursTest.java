package ca.vinaitsolution.vinafoodservice.integration.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceAbsente;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EnvoiNonRelancable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.BilanChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CadencesComptables;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CapaciteComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChargementComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeExterne;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Correspondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FraicheurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneRejetee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SuiviEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TableCorrespondances;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEnvoiComptable;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Valeurs du connecteur financier (VF-27) : codes, correspondances, suivi d'envoi, bilan et fraîcheur des chargements. */
class ComptabiliteValeursTest {

    private static final Instant LE = Instant.parse("2026-12-01T14:00:00Z");
    private static final UUID SITE = UUID.fromString("0f27a5e0-0000-4000-8000-000000000001");

    @ParameterizedTest
    @ValueSource(strings = {"CC100", "a", "FRN-01/2027_x.y", "1234567890123456789012345678901234567890"})
    void doitAdmettreUnCodeComptable(String code) {
        // Act
        CodeExterne lu = new CodeExterne(code);

        // Assert
        assertThat(lu.valeur()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "-CC", "CC 100", "CC;1", "12345678901234567890123456789012345678901"})
    void doitRefuserUnCodeComptableInvalide(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeExterne(code))
                .satisfies(erreur -> assertThat(erreur.erreurs().getFirst().code()).isEqualTo(CodeExterne.INVALIDE));
    }

    @Test
    void doitExigerChaqueElementDUneCorrespondance() {
        // Arrange
        CodeExterne code = new CodeExterne("CC100");
        List<ThrowingCallable> appels = List.of(
                () -> new Correspondance(null, code, SITE),
                () -> new Correspondance(TypeCorrespondance.CENTRE_COUTS, null, SITE),
                () -> new Correspondance(TypeCorrespondance.CENTRE_COUTS, code, null));

        // Act & Assert
        assertThat(appels).allSatisfy(appel -> assertThatNullPointerException().isThrownBy(appel));
    }

    @Test
    void doitDistinguerLesCodesDUnMemeType() {
        // Arrange
        UUID autreSite = UUID.randomUUID();
        TableCorrespondances table = new TableCorrespondances(List.of(
                new Correspondance(TypeCorrespondance.CENTRE_COUTS, new CodeExterne("CC200"), autreSite),
                new Correspondance(TypeCorrespondance.CENTRE_COUTS, new CodeExterne("CC100"), SITE)));

        // Act
        List<String> traductions = List.of(table.interne(TypeCorrespondance.CENTRE_COUTS, "CC100").toString(),
                table.externe(TypeCorrespondance.CENTRE_COUTS, SITE));

        // Assert
        assertThat(traductions).containsExactly(SITE.toString(), "CC100");
    }

    @Test
    void doitTraduireUnCodeDansLesDeuxSensSelonSonType() {
        // Arrange
        TableCorrespondances table = new TableCorrespondances(List.of(
                new Correspondance(TypeCorrespondance.FOURNISSEUR, new CodeExterne("CC100"), UUID.randomUUID()),
                new Correspondance(TypeCorrespondance.CENTRE_COUTS, new CodeExterne("CC100"), SITE)));

        // Act
        UUID interne = table.interne(TypeCorrespondance.CENTRE_COUTS, "CC100");

        // Assert
        assertThat(interne).isEqualTo(SITE);
        assertThat(table.externe(TypeCorrespondance.CENTRE_COUTS, SITE)).isEqualTo("CC100");
    }

    @Test
    void doitNommerLaNatureDUneCorrespondanceAbsente() {
        // Arrange
        TableCorrespondances table = new TableCorrespondances(List.of());

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceAbsente.class).isThrownBy(() -> table.interne(TypeCorrespondance.ARTICLE, "X"))
                .satisfies(erreur -> assertThat(erreur.code()).isEqualTo(CorrespondanceAbsente.ARTICLE));
    }

    @Test
    void doitNommerLeCentreDeCoutsAbsent() {
        // Arrange
        TableCorrespondances table = new TableCorrespondances(List.of());

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceAbsente.class).isThrownBy(() -> table.interne(TypeCorrespondance.CENTRE_COUTS, null))
                .satisfies(erreur -> assertThat(erreur.code()).isEqualTo(CorrespondanceAbsente.CENTRE_COUTS));
    }

    @Test
    void doitNommerLeFournisseurAbsent() {
        // Arrange
        TableCorrespondances table = new TableCorrespondances(List.of());

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceAbsente.class).isThrownBy(() -> table.externe(TypeCorrespondance.FOURNISSEUR, SITE))
                .satisfies(erreur -> assertThat(erreur.code()).isEqualTo(CorrespondanceAbsente.FOURNISSEUR));
    }

    @Test
    void doitRefuserUneTableAuDelaDuMaximum() {
        // Arrange
        Correspondance une = new Correspondance(TypeCorrespondance.ARTICLE, new CodeExterne("A"), SITE);
        List<Correspondance> trop = Collections.nCopies(TableCorrespondances.MAXIMUM + 1, une);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new TableCorrespondances(trop));
    }

    @Test
    void doitExigerUnIdentifiantInternePourTraduireVersLExterieur() {
        // Arrange
        TableCorrespondances table = new TableCorrespondances(List.of());

        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> table.externe(TypeCorrespondance.FOURNISSEUR, null));
    }

    @Test
    void doitRelierChaqueDonneeEtChaqueEnvoiASaCapacite() {
        // Act
        List<CapaciteComptable> capacites = List.of(TypeChargement.BUDGETS.capacite(), TypeChargement.FACTURES.capacite(),
                TypeChargement.PAIEMENTS.capacite(), TypeEnvoiComptable.ENGAGEMENT.capacite(), TypeEnvoiComptable.DEMANDE_CREDIT.capacite(),
                TypeEnvoiComptable.DEMANDE_CHARGE.capacite());

        // Assert
        assertThat(capacites).containsExactly(CapaciteComptable.BUDGETS, CapaciteComptable.FACTURES, CapaciteComptable.PAIEMENTS,
                CapaciteComptable.ENGAGEMENTS, CapaciteComptable.DEMANDES, CapaciteComptable.DEMANDES);
    }

    @Test
    void doitDonnerLaCadenceDeChaqueDonnee() {
        // Arrange
        CadencesComptables cadences = new CadencesComptables(new FrequenceTirage(24), new FrequenceTirage(168));

        // Act
        List<Integer> heures = List.of(cadences.de(TypeChargement.BUDGETS).heures(), cadences.de(TypeChargement.FACTURES).heures(),
                cadences.de(TypeChargement.PAIEMENTS).heures());

        // Assert
        assertThat(heures).containsExactly(24, 168, 168);
    }

    @Test
    void doitExigerLesDeuxCadences() {
        // Arrange
        List<ThrowingCallable> appels = List.of(
                () -> new CadencesComptables(null, FrequenceTirage.A_LA_DEMANDE),
                () -> new CadencesComptables(FrequenceTirage.A_LA_DEMANDE, null));

        // Act & Assert
        assertThat(appels).allSatisfy(appel -> assertThatNullPointerException().isThrownBy(appel));
    }

    @Test
    void doitExigerLaValeurDesIdentifiants() {
        // Arrange
        List<ThrowingCallable> appels = List.of(
                () -> new EnvoiComptableId(null),
                () -> new ChargementComptableId(null));

        // Act & Assert
        assertThat(appels).allSatisfy(appel -> assertThatNullPointerException().isThrownBy(appel));
    }

    @Test
    void doitSuivreUnEnvoiDeSaProgrammationASaRelance() {
        // Arrange
        SuiviEnvoi programme = SuiviEnvoi.programme(LE);
        SuiviEnvoi abandonne = new SuiviEnvoi(EtatEnvoi.ABANDONNE, 6, Optional.empty(), Optional.of("x"), LE, Optional.empty());

        // Act
        SuiviEnvoi relance = abandonne.relance(LE.plusSeconds(60));

        // Assert
        assertThat(List.of(programme.estDu(LE), programme.estDu(LE.minusSeconds(1)), relance.estDu(LE.plusSeconds(60))))
                .containsExactly(true, false, true);
        assertThat(relance.essais()).isZero();
        assertThat(relance.dernierCode()).contains("x");
        assertThat(programme.reussi(LE).etat()).isEqualTo(EtatEnvoi.ENVOYE);
        assertThat(programme.reussi(LE).estDu(LE)).isFalse();
        assertThat(programme.differe(LE.plusSeconds(30)).prochainEssai()).contains(LE.plusSeconds(30));
    }

    @Test
    void doitAbandonnerUnEnvoiAuDernierEssaiPermis() {
        // Arrange
        SuiviEnvoi presqueAbandonne = new SuiviEnvoi(EtatEnvoi.EN_ATTENTE, PolitiqueResilience.PAR_DEFAUT.essaisMaximum() - 1,
                Optional.of(LE), Optional.empty(), LE, Optional.empty());

        // Act
        SuiviEnvoi abandonne = presqueAbandonne.echoue("integration.echanges.reseau", LE, PolitiqueResilience.PAR_DEFAUT);

        // Assert
        assertThat(abandonne.etat()).isEqualTo(EtatEnvoi.ABANDONNE);
        assertThat(abandonne.prochainEssai()).isEmpty();
        assertThat(SuiviEnvoi.programme(LE).echoue("c", LE, PolitiqueResilience.PAR_DEFAUT).etat()).isEqualTo(EtatEnvoi.EN_ATTENTE);
    }

    @Test
    void doitRefuserDeRelancerUnEnvoiNonAbandonne() {
        // Arrange
        SuiviEnvoi programme = SuiviEnvoi.programme(LE);

        // Act & Assert
        assertThatExceptionOfType(EnvoiNonRelancable.class).isThrownBy(() -> programme.relance(LE));
    }

    @Test
    void doitRefuserUnSuiviIncomplet() {
        // Arrange
        List<ThrowingCallable> appels1 = List.of(
                () -> new SuiviEnvoi(EtatEnvoi.EN_ATTENTE, -1, Optional.empty(), Optional.empty(), LE, Optional.empty()));
        List<ThrowingCallable> appels2 = List.of(
                () -> new SuiviEnvoi(null, 0, Optional.empty(), Optional.empty(), LE, Optional.empty()),
                () -> new SuiviEnvoi(EtatEnvoi.EN_ATTENTE, 0, null, Optional.empty(), LE, Optional.empty()),
                () -> new SuiviEnvoi(EtatEnvoi.EN_ATTENTE, 0, Optional.empty(), null, LE, Optional.empty()),
                () -> new SuiviEnvoi(EtatEnvoi.EN_ATTENTE, 0, Optional.empty(), Optional.empty(), null, Optional.empty()),
                () -> new SuiviEnvoi(EtatEnvoi.EN_ATTENTE, 0, Optional.empty(), Optional.empty(), LE, null));

        // Act & Assert
        assertThat(List.of(appels1, appels2)).satisfiesExactly(liste -> assertThat(liste).allSatisfy(appel -> assertThatIllegalArgumentException().isThrownBy(appel)), liste -> assertThat(liste).allSatisfy(appel -> assertThatNullPointerException().isThrownBy(appel)));
    }

    @Test
    void doitBornerEtNettoyerLaReferenceDUneLigneRejetee() {
        // Act
        LigneRejetee longue = new LigneRejetee(1, Optional.of("  " + "R".repeat(50) + " "), "motif");

        // Assert
        assertThat(longue.reference()).contains("R".repeat(LigneRejetee.REFERENCE_MAXIMUM));
        assertThat(new LigneRejetee(2, Optional.of("  "), "m").reference()).isEmpty();
        assertThat(new LigneRejetee(3, Optional.of("FAC-1"), "m").reference()).contains("FAC-1");
    }

    @Test
    void doitRefuserUneLigneRejeteeSansRangNiMotif() {
        // Arrange
        List<ThrowingCallable> appels1 = List.of(
                () -> new LigneRejetee(0, Optional.empty(), "m"));
        List<ThrowingCallable> appels2 = List.of(
                () -> new LigneRejetee(1, null, "m"),
                () -> new LigneRejetee(1, Optional.empty(), null));

        // Act & Assert
        assertThat(List.of(appels1, appels2)).satisfiesExactly(liste -> assertThat(liste).allSatisfy(appel -> assertThatIllegalArgumentException().isThrownBy(appel)), liste -> assertThat(liste).allSatisfy(appel -> assertThatNullPointerException().isThrownBy(appel)));
    }

    @Test
    void doitCompterChaqueLigneLueDansLeBilan() {
        // Arrange
        LigneRejetee rejet = new LigneRejetee(3, Optional.of("B"), "motif");

        // Act
        BilanChargement bilan = BilanChargement.VIDE.importee().dejaPresente().rejetee(rejet);

        // Assert
        assertThat(bilan).isEqualTo(new BilanChargement(3, 1, 1, List.of(rejet)));
    }

    @Test
    void doitRefuserUnBilanIncoherent() {
        // Arrange
        List<ThrowingCallable> appels = List.of(
                () -> new BilanChargement(1, 0, 0, List.of()),
                () -> new BilanChargement(0, -1, 1, List.of()),
                () -> new BilanChargement(0, 1, -1, List.of()));

        // Act & Assert
        assertThat(appels).allSatisfy(appel -> assertThatIllegalArgumentException().isThrownBy(appel));
    }

    @Test
    void doitSignalerLeRetardQuandLeDernierEchangeAEchoue() {
        // Act
        List<Boolean> retards = List.of(FraicheurComptable.INCONNUE.estEnRetard(),
                new FraicheurComptable(Optional.of(LE), Optional.empty()).estEnRetard(),
                new FraicheurComptable(Optional.of(LE), Optional.of(LE.minusSeconds(1))).estEnRetard(),
                new FraicheurComptable(Optional.of(LE), Optional.of(LE.plusSeconds(1))).estEnRetard(),
                new FraicheurComptable(Optional.empty(), Optional.of(LE)).estEnRetard());

        // Assert
        assertThat(retards).containsExactly(false, false, false, true, true);
    }

    @Test
    void doitExigerLesDeuxInstantsDeFraicheur() {
        // Arrange
        List<ThrowingCallable> appels = List.of(
                () -> new FraicheurComptable(null, Optional.empty()),
                () -> new FraicheurComptable(Optional.empty(), null));

        // Act & Assert
        assertThat(appels).allSatisfy(appel -> assertThatNullPointerException().isThrownBy(appel));
    }
}
