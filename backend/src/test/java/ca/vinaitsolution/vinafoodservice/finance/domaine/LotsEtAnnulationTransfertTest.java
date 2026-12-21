package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.TransfertAnnule;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ChargeInterneId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LotTransfere;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SortieLigne;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.GERANT;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.LE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.ligne;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.modification;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Lots d'un transfert et annulation en transit (VF-58, EF-54, EF-34 ; ADR 0185). */
class LotsEtAnnulationTransfertTest {

    private static final LotTransfere.Tracabilite TRACABILITE = new LotTransfere.Tracabilite(Optional.of("FOUR-778"),
            Optional.of(LocalDate.of(2027, 2, 10)), Optional.empty());

    private static final LotTransfere PREMIER = new LotTransfere(UUID.randomUUID(), TRACABILITE, new Quantite(q("3")));
    private static final LotTransfere SECOND = new LotTransfere(UUID.randomUUID(), TRACABILITE, new Quantite(q("4")));

    private final LocataireId locataire = FinanceFabrique.locataire();
    private final Itineraire itineraire = FinanceFabrique.itineraire();

    @Test
    void doitDesignerUnLotSansTracabilite() {
        // Arrange
        UUID lot = UUID.randomUUID();

        // Act
        LotTransfere designe = LotTransfere.designe(lot, new Quantite(q("3")));

        // Assert
        assertThat(designe.tracabilite()).isEqualTo(LotTransfere.Tracabilite.INCONNUE);
        assertThat(designe.quantite().valeur()).isEqualByComparingTo("3");
    }

    @Test
    void doitReduireUnLotEnGardantSaTracabilite() {
        // Arrange
        UUID lot = UUID.randomUUID();
        LotTransfere entier = new LotTransfere(lot, TRACABILITE, new Quantite(q("3")));

        // Act
        LotTransfere reduit = entier.pour(new Quantite(q("1")));

        // Assert
        assertThat(reduit).isEqualTo(new LotTransfere(lot, TRACABILITE, new Quantite(q("1"))));
    }

    @Test
    void doitRefuserUnePartDeLotNulle() {
        // Arrange
        UUID lot = UUID.randomUUID();
        Quantite nulle = new Quantite(q("0"));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> LotTransfere.designe(lot, nulle));
    }

    @ParameterizedTest(name = "{index}")
    @MethodSource("incompletes")
    void doitExigerChaqueChampDUnLotDeSaSortieEtDeLAnnulation(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> incompletes() {
        UUID lot = UUID.randomUUID();
        Quantite une = new Quantite(q("1"));
        Optional<String> aucun = Optional.empty();
        Motif motif = new Motif("Camion en panne");
        LocataireId locataire = FinanceFabrique.locataire();
        TransfertAnnule.Sites sites = new TransfertAnnule.Sites(UUID.randomUUID(), UUID.randomUUID());
        return Stream.of(() -> new LotTransfere(lot, null, une), () -> new LotTransfere.Tracabilite(aucun, null, Optional.empty()),
                () -> new SortieLigne(null, List.of()), () -> new TransfertIntersite.Annulation(null, motif),
                () -> new TransfertAnnule.Sites(null, UUID.randomUUID()),
                () -> new TransfertAnnule(locataire, UUID.randomUUID(), "T-2026-0001", sites, q("1"), null));
    }

    @Test
    void doitRefuserDesLotsQuiDepassentLaQuantiteDeLaLigne() {
        // Arrange
        LigneTransfert ligne = ligne(1, "5", "1");
        List<LotTransfere> excedent = List.of(LotTransfere.designe(UUID.randomUUID(), new Quantite(q("5.001"))));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new LigneTransfert(1, ligne.objet(), ligne.quantite(),
                ligne.valorisation(), Optional.empty(), excedent));
    }

    @Test
    void doitRemplacerLesLotsDesignesParLesLotsSortisALExpedition() {
        // Arrange
        LigneTransfert designee = avecLots(ligne(1, "5", "1"), LotTransfere.designe(UUID.randomUUID(), new Quantite(q("2"))));
        LotTransfere sorti = new LotTransfere(UUID.randomUUID(), TRACABILITE, new Quantite(q("5")));
        TransfertIntersite transfert = FinanceFabrique.transfert(locataire, itineraire, SeuilApprobation.AUCUN, List.of(designee));

        // Act
        transfert.expedier(List.of(new SortieLigne(Valorisation.de(q("5"), q("1.80")), List.of(sorti))), LE);

        // Assert
        assertThat(transfert.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.lots()).containsExactly(sorti);
            assertThat(ligne.valorisation().coutUnitaire()).isEqualByComparingTo("1.80");
            assertThat(ligne.valoriser(Valorisation.de(q("5"), q("2"))).lots()).containsExactly(sorti);
        });
    }

    @Test
    void doitNeRienRecevoirDesLotsAvantLaReception() {
        // Arrange
        LigneTransfert ligne = avecLots(ligne(1, "10", "1"), PREMIER, SECOND);

        // Act
        List<LotTransfere> recus = ligne.lotsRecus();

        // Assert
        assertThat(recus).isEmpty();
    }

    @ParameterizedTest(name = "{0} reçus sur 10")
    @MethodSource("manques")
    void doitRetirerUnManqueDAbordDeLaPartHorsLotPuisDesDerniersLots(String recue, List<LotTransfere> attendus) {
        // Arrange
        LigneTransfert ligne = avecLots(ligne(1, "10", "1"), PREMIER, SECOND);

        // Act
        List<LotTransfere> recus = ligne.recevoir(new Quantite(q(recue))).lotsRecus();

        // Assert
        assertThat(recus).containsExactlyElementsOf(attendus);
    }

    static Stream<Arguments> manques() {
        return Stream.of(Arguments.of("10", List.of(PREMIER, SECOND)), Arguments.of("7", List.of(PREMIER, SECOND)),
                Arguments.of("5", List.of(PREMIER, SECOND.pour(new Quantite(q("2"))))), Arguments.of("0", List.of()));
    }

    @Test
    void doitGarderLesLotsALaReception() {
        // Arrange
        LotTransfere lot = new LotTransfere(UUID.randomUUID(), TRACABILITE, new Quantite(q("5")));
        TransfertIntersite transfert = FinanceFabrique.transfert(locataire, itineraire, SeuilApprobation.AUCUN, List.of(ligne(1, "5", "1")));
        transfert.expedier(List.of(new SortieLigne(Valorisation.de(q("5"), q("1")), List.of(lot))), LE);

        // Act
        transfert.recevoir(new TransfertIntersite.ReceptionSaisie(List.of(new Quantite(q("5"))), Optional.empty()),
                modification(0, GERANT), new ChargeInterneId(UUID.randomUUID()));

        // Assert
        assertThat(transfert.lignes()).singleElement().satisfies(ligne -> assertThat(ligne.lotsRecus()).containsExactly(lot));
    }

    @Test
    void doitAnnulerUnTransfertEnTransitAvecSonMotif() {
        // Arrange
        TransfertIntersite transfert = FinanceFabrique.enTransit(locataire, itineraire);
        Motif motif = new Motif("Camion en panne");

        // Act
        transfert.annuler(motif, modification(0, GERANT));

        // Assert
        assertThat(transfert.etat()).isEqualTo(EtatTransfert.ANNULE);
        assertThat(transfert.revision().version().numero()).isEqualTo(1);
        assertThat(transfert.suivi().expedieLe()).contains(LE);
        assertThat(transfert.suivi().reception()).isEmpty();
        assertThat(transfert.suivi().annulation()).hasValueSatisfying(annulation -> {
            assertThat(annulation.motif()).isEqualTo(motif);
            assertThat(annulation.acte().par()).isEqualTo(GERANT);
            assertThat(annulation.acte().le()).isEqualTo(LE.plusSeconds(60));
        });
        assertThat(transfert.valeurRecue()).isEqualByComparingTo("0");
    }

    @Test
    void doitRefuserDAnnulerUnTransfertQuiNEstPasEnTransit() {
        // Arrange
        TransfertIntersite aApprouver = FinanceFabrique.transfert(locataire, itineraire, FinanceFabrique.seuil("1"),
                List.of(ligne(1, "5", "1")));
        TransfertIntersite recu = FinanceFabrique.enTransit(locataire, itineraire);
        recu.recevoir(new TransfertIntersite.ReceptionSaisie(List.of(new Quantite(q("5"))), Optional.empty()), modification(0, GERANT),
                new ChargeInterneId(UUID.randomUUID()));
        TransfertIntersite annule = FinanceFabrique.enTransit(locataire, itineraire);
        annule.annuler(new Motif("Erreur de site"), modification(0, CHEF));
        Motif motif = new Motif("Trop tard");

        List<ThrowingCallable> transitions = List.of(() -> aApprouver.annuler(motif, modification(0, CHEF)),
                () -> recu.annuler(motif, modification(1, CHEF)), () -> annule.annuler(motif, modification(1, CHEF)),
                () -> annule.recevoir(new TransfertIntersite.ReceptionSaisie(List.of(new Quantite(q("5"))), Optional.empty()),
                        modification(1, GERANT), new ChargeInterneId(UUID.randomUUID())));

        // Act
        List<Throwable> erreurs = transitions.stream().map(Assertions::catchThrowable).toList();

        // Assert
        assertThat(erreurs).hasSize(4).allSatisfy(erreur -> assertThat(erreur).isInstanceOf(TransitionInvalide.class));
    }

    @Test
    void doitRefuserUneAnnulationSurUneVersionDepassee() {
        // Arrange
        TransfertIntersite transfert = FinanceFabrique.enTransit(locataire, itineraire);
        Motif motif = new Motif("Camion en panne");

        // Act
        Throwable erreur = catchThrowable(() -> transfert.annuler(motif, modification(3, CHEF)));

        // Assert
        assertThat(erreur).isInstanceOf(ModificationConcurrente.class);
        assertThat(transfert.etat()).isEqualTo(EtatTransfert.EN_TRANSIT);
    }

    @Test
    void doitPorterLeTenantDansLEvenementDAnnulation() {
        // Arrange
        TransfertAnnule.Sites sites = new TransfertAnnule.Sites(UUID.randomUUID(), UUID.randomUUID());

        // Act
        TransfertAnnule evenement = new TransfertAnnule(locataire, UUID.randomUUID(), "T-2026-0001", sites, q("1"), LE);

        // Assert
        assertThat(evenement.locataire()).isEqualTo(locataire);
    }

    private static LigneTransfert avecLots(LigneTransfert ligne, LotTransfere... lots) {
        return new LigneTransfert(ligne.rang(), ligne.objet(), ligne.quantite(), ligne.valorisation(), ligne.quantiteRecue(), List.of(lots));
    }
}
