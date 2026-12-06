package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ImputationsLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RaisonImputation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.LotsFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/** Lots, caractéristiques et imputations (VF-12, EF-34 ; ADR 0132). */
class LotTest {

    private final Ecriture ecriture = LotsFabrique.ecriture(InventaireFabrique.locataire(), InventaireFabrique.site());

    @Test
    void doitRetirerLesEspacesDuNumeroEtTenirUnNumeroBlancPourAbsent() {
        // Act
        CaracteristiquesLot blanc = new CaracteristiquesLot(Optional.empty(), Optional.of("   "), Optional.empty());

        // Assert
        assertThat(blanc.numero()).isEmpty();
        assertThat(blanc.estIdentifiable()).isFalse();
        assertThat(new CaracteristiquesLot(Optional.empty(), Optional.of("  L-7 "), Optional.empty()).numero()).contains("L-7");
    }

    @Test
    void doitTenirPourIdentifiableUnLotAvecPeremptionOuNumero() {
        // Act
        boolean parPeremption = new CaracteristiquesLot(Optional.of(JOUR), Optional.empty(), Optional.empty()).estIdentifiable();

        // Assert
        assertThat(parPeremption).isTrue();
        assertThat(new CaracteristiquesLot(Optional.empty(), Optional.of("L-1"), Optional.empty()).estIdentifiable()).isTrue();
    }

    @Test
    void doitAccepterUnNumeroDeQuaranteCaracteresEtRefuserAuDela() {
        // Arrange
        String quarante = "N".repeat(CaracteristiquesLot.NUMERO_MAX);

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class,
                () -> new CaracteristiquesLot(Optional.empty(), Optional.of(quarante + "N"), Optional.empty()));

        // Assert
        assertThat(new CaracteristiquesLot(Optional.empty(), Optional.of(quarante), Optional.empty()).numero()).contains(quarante);
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("numeroLot", CaracteristiquesLot.NUMERO_TROP_LONG));
    }

    @Test
    void doitRefuserUnLotSansPeremptionNiNumero() {
        // Arrange
        CaracteristiquesLot anonyme = new CaracteristiquesLot(Optional.empty(), Optional.empty(), Optional.empty());

        // Act
        Throwable erreur = catchThrowable(() -> new Lot(LotsFabrique.lotId(), ecriture, InventaireFabrique.denree(),
                InventaireFabrique.unite(), anonyme, Optional.empty(), Optional.empty()));

        // Assert
        assertThat(erreur).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRefuserUnLotCongeleSansDateLimite() {
        // Arrange
        CaracteristiquesLot sansPeremption = new CaracteristiquesLot(Optional.empty(), Optional.of("L-1"), Optional.empty());

        // Act
        Throwable erreur = catchThrowable(() -> new Lot(LotsFabrique.lotId(), ecriture, InventaireFabrique.denree(),
                InventaireFabrique.unite(), sansPeremption, Optional.of(JOUR), Optional.empty()));

        // Assert
        assertThat(erreur).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitCongelerEnUnLotEnfantPerimeALaDateLimite() {
        // Arrange
        Lot origine = LotsFabrique.lot(ecriture, InventaireFabrique.denree(), InventaireFabrique.unite(), JOUR.plusDays(2));
        LieuId congelateur = LotsFabrique.lieu();
        LotId nouveau = LotsFabrique.lotId();

        // Act
        Lot congele = origine.congeler(nouveau, ecriture, new Lot.MiseAuCongelateur(JOUR, JOUR.plusMonths(3), congelateur));

        // Assert
        assertThat(congele.id()).isEqualTo(nouveau);
        assertThat(congele.parent()).contains(origine.id());
        assertThat(congele.denree()).isEqualTo(origine.denree());
        assertThat(congele.unite()).isEqualTo(origine.unite());
        assertThat(congele.congeleLe()).contains(JOUR);
        assertThat(congele.caracteristiques().peremption()).contains(JOUR.plusMonths(3));
        assertThat(congele.caracteristiques().numero()).contains("L-2026-12");
        assertThat(congele.caracteristiques().lieu()).contains(congelateur);
    }

    @Test
    void doitDonnerAuStockHorsLotCongeleUneDateLimiteSansNumero() {
        // Arrange
        LieuId congelateur = LotsFabrique.lieu();

        // Act
        CaracteristiquesLot caracteristiques = new Lot.MiseAuCongelateur(JOUR, JOUR.plusDays(14), congelateur).caracteristiques();

        // Assert
        assertThat(caracteristiques).isEqualTo(new CaracteristiquesLot(Optional.of(JOUR.plusDays(14)), Optional.empty(),
                Optional.of(congelateur)));
    }

    @Test
    void doitRefuserUneImputationNulle() {
        // Act
        Throwable erreur = catchThrowable(() -> new ImputationLot(LotsFabrique.lotId(), BigDecimal.ZERO, RaisonImputation.CREATION,
                Optional.empty()));

        // Assert
        assertThat(erreur).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitFigerLesImputationsEcritesEnsemble() {
        // Arrange
        List<ImputationLot> source = new ArrayList<>(List.of(new ImputationLot(LotsFabrique.lotId(), BigDecimal.ONE,
                RaisonImputation.CREATION, Optional.empty())));
        ImputationsLots imputations = new ImputationsLots(ecriture, source);

        // Act
        source.clear();

        // Assert
        assertThat(imputations.imputations()).hasSize(1);
    }

    @Test
    void doitPorterLeSoldeDUnLot() {
        // Arrange
        LotId lot = LotsFabrique.lotId();

        // Act
        SoldeLot solde = new SoldeLot(lot, Optional.of(JOUR), InventaireFabrique.LE, BigDecimal.TEN);

        // Assert
        assertThat(solde.lot()).isEqualTo(lot);
        assertThat(solde.restant()).isEqualByComparingTo("10");
    }
}
