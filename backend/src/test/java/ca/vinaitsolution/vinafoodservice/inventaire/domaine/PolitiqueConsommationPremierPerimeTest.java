package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueConsommationPremierPerime;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RaisonImputation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.LotsFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;

/** Premier périmé, premier sorti (VF-12, EF-34 ; ADR 0132). */
class PolitiqueConsommationPremierPerimeTest {

    private static final Instant LE = InventaireFabrique.LE;

    private final PolitiqueConsommationPremierPerime politique = new PolitiqueConsommationPremierPerime();
    private final MouvementId mouvement = new MouvementId(UUID.randomUUID());

    @Test
    void doitConsommerLaPeremptionLaPlusProcheDAbord() {
        // Arrange
        SoldeLot tardif = solde(Optional.of(JOUR.plusDays(10)), LE, "5");
        SoldeLot proche = solde(Optional.of(JOUR.plusDays(2)), LE.plusSeconds(60), "3");

        // Act
        List<ImputationLot> imputations = politique.consommer(new BigDecimal("4"), List.of(tardif, proche), mouvement);

        // Assert
        assertThat(imputations).containsExactly(
                new ImputationLot(proche.lot(), new BigDecimal("-3"), RaisonImputation.MOUVEMENT, Optional.of(mouvement)),
                new ImputationLot(tardif.lot(), new BigDecimal("-1"), RaisonImputation.MOUVEMENT, Optional.of(mouvement)));
    }

    @Test
    void doitConsommerLesLotsSansPeremptionEnDernierPuisLePlusAncien() {
        // Arrange
        SoldeLot sansDateRecent = solde(Optional.empty(), LE.plusSeconds(60), "2");
        SoldeLot sansDateAncien = solde(Optional.empty(), LE, "2");
        SoldeLot date = solde(Optional.of(JOUR.plusYears(1)), LE.plusSeconds(120), "1");

        // Act
        List<ImputationLot> imputations = politique.consommer(new BigDecimal("4"), List.of(sansDateRecent, sansDateAncien, date),
                mouvement);

        // Assert
        assertThat(imputations).extracting(ImputationLot::lot).containsExactly(date.lot(), sansDateAncien.lot(), sansDateRecent.lot());
        assertThat(imputations).extracting(ImputationLot::quantite).containsExactly(new BigDecimal("-1"), new BigDecimal("-2"),
                new BigDecimal("-1"));
    }

    @Test
    void doitDepartagerParLIdentifiantAEgalite() {
        // Arrange
        SoldeLot premier = new SoldeLot(new LotId(new UUID(0, 1)), Optional.of(JOUR), LE, BigDecimal.ONE);
        SoldeLot second = new SoldeLot(new LotId(new UUID(0, 2)), Optional.of(JOUR), LE, BigDecimal.ONE);

        // Act
        List<ImputationLot> imputations = politique.consommer(BigDecimal.ONE, List.of(second, premier), mouvement);

        // Assert
        assertThat(imputations).extracting(ImputationLot::lot).containsExactly(premier.lot());
    }

    @Test
    void doitIgnorerLesLotsEpuisesEtSArreterQuandToutEstPris() {
        // Arrange
        SoldeLot epuise = solde(Optional.of(JOUR), LE, "0");
        SoldeLot negatif = solde(Optional.of(JOUR), LE, "-1");
        SoldeLot suffisant = solde(Optional.of(JOUR.plusDays(1)), LE, "10");
        SoldeLot inutile = solde(Optional.of(JOUR.plusDays(2)), LE, "10");

        // Act
        List<ImputationLot> imputations = politique.consommer(new BigDecimal("2"), List.of(epuise, negatif, suffisant, inutile),
                mouvement);

        // Assert
        assertThat(imputations).extracting(ImputationLot::lot).containsExactly(suffisant.lot());
    }

    @Test
    void doitLaisserHorsLotCeQueLesLotsNeCouvrentPas() {
        // Arrange
        SoldeLot seul = solde(Optional.of(JOUR), LE, "1");

        // Act
        List<ImputationLot> imputations = politique.consommer(new BigDecimal("5"), List.of(seul), mouvement);

        // Assert
        assertThat(imputations).extracting(ImputationLot::quantite).containsExactly(new BigDecimal("-1"));
        assertThat(politique.consommer(BigDecimal.ONE, List.of(), mouvement)).isEmpty();
    }

    private static SoldeLot solde(Optional<LocalDate> peremption, Instant creeLe, String restant) {
        return new SoldeLot(LotsFabrique.lotId(), peremption, creeLe, new BigDecimal(restant));
    }
}
