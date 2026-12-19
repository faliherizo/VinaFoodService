package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ImputationEnEchecIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ImputationNonRelancable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.politique.PolitiqueRepriseImputations;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatReprise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** File de reprise des imputations (VF-41, ADR 0169) : cadence 1-2-4-8-16 minutes, abandon au 6e échec, reprise et relance. */
class RepriseImputationsTest {

    private static final Instant LE = Instant.parse("2026-12-15T14:00:00Z");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final FaitBudgetaire.Ligne ligne = new FaitBudgetaire.Ligne(UUID.randomUUID(), NatureEcriture.AJUSTEMENT, new BigDecimal("-12.00"));
    private final FaitBudgetaire fait = new FaitBudgetaire.Ecritures(SourceEcriture.DEMANDE, UUID.randomUUID(),
            new FaitBudgetaire.Reference("CR-2026-0001", LocalDate.of(2026, 12, 15), "CAD"), List.of(ligne));

    private ImputationEnEchec consignee() {
        return ImputationEnEchec.consigner(new ImputationEnEchecId(UUID.randomUUID()), locataire, fait,
                new ImputationEnEchec.Echec("PessimisticLockException", LE));
    }

    @Test
    void doitProgrammerLeProchainEssaiSelonLaCadenceEtAbandonnerAuSixiemeEchec() {
        // Act
        List<Optional<Instant>> essais = IntStream.rangeClosed(1, 7).mapToObj(echecs -> PolitiqueRepriseImputations.prochainEssai(echecs, LE))
                .toList();

        // Assert
        assertThat(essais).containsExactly(Optional.of(LE.plus(Duration.ofMinutes(1))), Optional.of(LE.plus(Duration.ofMinutes(2))),
                Optional.of(LE.plus(Duration.ofMinutes(4))), Optional.of(LE.plus(Duration.ofMinutes(8))),
                Optional.of(LE.plus(Duration.ofMinutes(16))), Optional.empty(), Optional.empty());
    }

    @Test
    void doitRefuserUnNombreDEchecsNul() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> PolitiqueRepriseImputations.prochainEssai(0, LE));
    }

    @Test
    void doitConsignerUnPremierEchecEnAttenteDUnEssaiDansUneMinute() {
        // Act
        ImputationEnEchec imputation = consignee();

        // Assert
        assertThat(imputation.locataire()).isEqualTo(locataire);
        assertThat(imputation.fait()).isEqualTo(fait);
        assertThat(imputation.consigneeLe()).isEqualTo(LE);
        assertThat(imputation.suivi()).isEqualTo(new ImputationEnEchec.Suivi(EtatReprise.EN_ATTENTE, 1,
                Optional.of(LE.plus(Duration.ofMinutes(1))), "PessimisticLockException", Optional.empty()));
    }

    @Test
    void doitAbandonnerAuDernierEchecPuisRelancerSansCompterLesEchecsPasses() {
        // Arrange
        ImputationEnEchec imputation = consignee();
        IntStream.rangeClosed(2, 5).forEach(essai -> imputation.echouer(new ImputationEnEchec.Echec("Panne" + essai, LE)));
        assertThat(imputation.suivi().etat()).isEqualTo(EtatReprise.EN_ATTENTE);
        assertThat(imputation.suivi().essais()).isEqualTo(5);

        // Act
        imputation.echouer(new ImputationEnEchec.Echec("Panne6", LE));

        // Assert
        assertThat(imputation.suivi()).isEqualTo(new ImputationEnEchec.Suivi(EtatReprise.ABANDONNEE, 6, Optional.empty(), "Panne6",
                Optional.empty()));
        imputation.relancer(LE.plusSeconds(60));
        assertThat(imputation.suivi()).isEqualTo(new ImputationEnEchec.Suivi(EtatReprise.EN_ATTENTE, 0, Optional.of(LE.plusSeconds(60)),
                "Panne6", Optional.empty()));
        assertThatThrownBy(() -> imputation.relancer(LE)).isInstanceOf(ImputationNonRelancable.class)
                .hasMessage(ImputationNonRelancable.CODE);
    }

    @Test
    void doitClorePuisRefuserLaRelanceDUneImputationReprise() {
        // Arrange
        ImputationEnEchec imputation = consignee();

        // Act
        imputation.reussir(LE.plusSeconds(90));

        // Assert
        assertThat(imputation.suivi()).isEqualTo(new ImputationEnEchec.Suivi(EtatReprise.REPRISE, 1, Optional.empty(),
                "PessimisticLockException", Optional.of(LE.plusSeconds(90))));
        assertThatThrownBy(() -> imputation.relancer(LE)).isInstanceOf(ImputationNonRelancable.class);
        assertThat(new ImputationEnEchecIntrouvable()).hasMessage("finance.imputation.introuvable");
    }

    @Test
    void doitTronquerLeCodeDEchecEtReconstituerUneImputation() {
        // Arrange
        String long81 = "X".repeat(81);
        ImputationEnEchec.Suivi suivi = new ImputationEnEchec.Suivi(EtatReprise.ABANDONNEE, 6, Optional.empty(), "Panne", Optional.empty());
        ImputationEnEchecId id = new ImputationEnEchecId(UUID.randomUUID());

        // Act
        ImputationEnEchec imputation = ImputationEnEchec.reconstituer(id, locataire, new ImputationEnEchec.Consignation(fait, LE), suivi);

        // Assert
        assertThat(new ImputationEnEchec.Echec(long81, LE).code()).hasSize(ImputationEnEchec.CODE_MAX);
        assertThat(new ImputationEnEchec.Echec("Court", LE).code()).isEqualTo("Court");
        assertThat(imputation.id()).isEqualTo(id);
        assertThat(imputation.suivi()).isEqualTo(suivi);
    }

    @Test
    void doitRefuserUnSuiviIncoherent() {
        // Arrange
        List<ThrowingCallable> suivis = List.of(
                () -> new ImputationEnEchec.Suivi(EtatReprise.EN_ATTENTE, -1, Optional.of(LE), "c", Optional.empty()),
                () -> new ImputationEnEchec.Suivi(EtatReprise.EN_ATTENTE, 1, Optional.empty(), "c", Optional.empty()),
                () -> new ImputationEnEchec.Suivi(EtatReprise.ABANDONNEE, 6, Optional.of(LE), "c", Optional.empty()),
                () -> new ImputationEnEchec.Suivi(EtatReprise.REPRISE, 1, Optional.empty(), "c", Optional.empty()),
                () -> new ImputationEnEchec.Suivi(EtatReprise.ABANDONNEE, 6, Optional.empty(), "c", Optional.of(LE)));

        // Act
        List<Throwable> refus = suivis.stream().map(Assertions::catchThrowable).toList();

        // Assert
        assertThat(refus).hasSize(5).allMatch(IllegalArgumentException.class::isInstance);
    }

    @Test
    void doitExigerChaqueDonneeDUnSuiviEtDUnEchec() {
        // Arrange
        List<ThrowingCallable> donnees = List.of(
                () -> new ImputationEnEchec.Suivi(null, 1, Optional.empty(), "c", Optional.empty()),
                () -> new ImputationEnEchec.Suivi(EtatReprise.REPRISE, 1, null, "c", Optional.of(LE)),
                () -> new ImputationEnEchec.Suivi(EtatReprise.REPRISE, 1, Optional.empty(), null, Optional.of(LE)),
                () -> new ImputationEnEchec.Suivi(EtatReprise.REPRISE, 1, Optional.empty(), "c", null),
                () -> new ImputationEnEchec.Echec(null, LE), () -> new ImputationEnEchec.Echec("c", null));

        // Act
        List<Throwable> refus = donnees.stream().map(Assertions::catchThrowable).toList();

        // Assert
        assertThat(refus).hasSize(6).allMatch(NullPointerException.class::isInstance);
    }

    @Test
    void doitExigerChaqueDonneeDUneImputation() {
        // Arrange
        ImputationEnEchecId id = new ImputationEnEchecId(UUID.randomUUID());
        ImputationEnEchec.Suivi suivi = consignee().suivi();
        ImputationEnEchec.Consignation consignation = new ImputationEnEchec.Consignation(fait, LE);
        List<ThrowingCallable> donnees = List.of(() -> ImputationEnEchec.reconstituer(null, locataire, consignation, suivi),
                () -> ImputationEnEchec.reconstituer(id, null, consignation, suivi), () -> ImputationEnEchec.reconstituer(id, locataire, null, suivi),
                () -> new ImputationEnEchec.Consignation(null, LE), () -> new ImputationEnEchec.Consignation(fait, null),
                () -> ImputationEnEchec.reconstituer(id, locataire, consignation, null), () -> new ImputationEnEchecId(null));

        // Act
        List<Throwable> refus = donnees.stream().map(Assertions::catchThrowable).toList();

        // Assert
        assertThat(refus).hasSize(7).allMatch(NullPointerException.class::isInstance);
    }

    @Test
    void doitDecrireUnFaitDAchatOuDEcrituresComplet() {
        // Arrange
        UUID commande = UUID.randomUUID();
        UUID facture = UUID.randomUUID();
        FaitBudgetaire.Piece piece = new FaitBudgetaire.Piece("F-1", LocalDate.of(2026, 12, 1));
        FaitBudgetaire.Reference reference = new FaitBudgetaire.Reference("T-1", LocalDate.of(2026, 12, 1), "CAD");

        // Act
        FaitBudgetaire achat = new FaitBudgetaire.Achat(commande, SourceEcriture.FACTURE, facture, Optional.of(piece));

        // Assert
        assertThat(achat.source()).isEqualTo(SourceEcriture.FACTURE);
        assertThat(achat.fait()).isEqualTo(facture);
        assertThat(fait.source()).isEqualTo(SourceEcriture.DEMANDE);
        assertThatIllegalArgumentException().isThrownBy(() -> new FaitBudgetaire.Ecritures(SourceEcriture.TRANSFERT, facture, reference,
                List.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new FaitBudgetaire.Ecritures(SourceEcriture.TRANSFERT, facture, reference,
                Collections.nCopies(FaitBudgetaire.LIGNES_MAX + 1, ligne)));
        assertThat(new FaitBudgetaire.Ecritures(SourceEcriture.TRANSFERT, facture, reference,
                Collections.nCopies(FaitBudgetaire.LIGNES_MAX, ligne)).lignes()).hasSize(FaitBudgetaire.LIGNES_MAX);
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Achat(null, SourceEcriture.FACTURE, facture, Optional.empty()));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Achat(commande, null, facture, Optional.empty()));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Achat(commande, SourceEcriture.FACTURE, null, Optional.empty()));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Achat(commande, SourceEcriture.FACTURE, facture, null));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Ecritures(null, facture, reference, List.of(ligne)));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Ecritures(SourceEcriture.TRANSFERT, null, reference,
                List.of(ligne)));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Ecritures(SourceEcriture.TRANSFERT, facture, null,
                List.of(ligne)));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Piece(null, LocalDate.MIN));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Piece("F", null));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Reference(null, LocalDate.MIN, "CAD"));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Reference("T", null, "CAD"));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Reference("T", LocalDate.MIN, null));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Ligne(null, NatureEcriture.AJUSTEMENT, BigDecimal.ONE));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Ligne(UUID.randomUUID(), null, BigDecimal.ONE));
        assertThatNullPointerException().isThrownBy(() -> new FaitBudgetaire.Ligne(UUID.randomUUID(), NatureEcriture.AJUSTEMENT, null));
    }
}
