package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.LotsFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ImputationsLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RaisonImputation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.LotsFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Contrat des lots et de leurs imputations (VF-12 ; ADR 0132), exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface LotRepositoryContrat {

    LotRepository lots();

    @Test
    default void doitRelireUnLotTelQuIlAEteEcrit() {
        // Arrange
        Ecriture ecriture = LotsFabrique.ecriture(InventaireFabrique.locataire(), InventaireFabrique.site());
        Lot origine = LotsFabrique.lot(ecriture, InventaireFabrique.denree(), InventaireFabrique.unite(), JOUR);
        lots().ajouter(origine);
        Lot congele = origine.congeler(LotsFabrique.lotId(), ecriture, new Lot.MiseAuCongelateur(JOUR, JOUR.plusMonths(3),
                LotsFabrique.lieu()));
        lots().ajouter(congele);

        // Act
        Optional<Lot> relu = lots().lot(ecriture.locataire(), congele.id());

        // Assert
        assertThat(relu).contains(congele);
        assertThat(lots().lot(ecriture.locataire(), origine.id())).contains(origine);
    }

    @Test
    default void doitIgnorerUnLotDUnAutreTenant() {
        // Arrange
        Lot lot = lotEcrit("5");

        // Act
        Optional<Lot> ailleurs = lots().lot(InventaireFabrique.locataire(), lot.id());

        // Assert
        assertThat(ailleurs).isEmpty();
        assertThat(lots().restant(InventaireFabrique.locataire(), lot.id())).isEqualByComparingTo("0");
    }

    @Test
    default void doitSommerLesImputationsDUnLot() {
        // Arrange
        Lot lot = lotEcrit("10");
        MouvementId sortie = new MouvementId(UUID.randomUUID());
        lots().imputer(new ImputationsLots(lot.creation(), List.of(new ImputationLot(lot.id(), new BigDecimal("-2.5"),
                RaisonImputation.MOUVEMENT, Optional.of(sortie)))));

        // Act
        BigDecimal restant = lots().restant(lot.creation().locataire(), lot.id());

        // Assert
        assertThat(restant).isEqualByComparingTo("7.5");
    }

    @Test
    default void doitListerLesSoldesPositifsDeLaDenreeAuSite() {
        // Arrange
        LocataireId locataire = InventaireFabrique.locataire();
        Ecriture ecriture = LotsFabrique.ecriture(locataire, InventaireFabrique.site());
        DenreeId denree = InventaireFabrique.denree();
        UniteId kg = InventaireFabrique.unite();
        Lot plein = LotsFabrique.lot(ecriture, denree, kg, JOUR);
        Lot epuise = LotsFabrique.lot(ecriture, denree, kg, JOUR.plusDays(1));
        Lot autreDenree = LotsFabrique.lot(ecriture, InventaireFabrique.denree(), kg, JOUR);
        Lot autreSite = LotsFabrique.lot(LotsFabrique.ecriture(locataire, InventaireFabrique.site()), denree, kg, JOUR);
        List.of(plein, epuise, autreDenree, autreSite).forEach(lots()::ajouter);
        lots().imputer(new ImputationsLots(ecriture, List.of(creation(plein, "4"), creation(epuise, "2"), creation(autreDenree, "1"))));
        lots().imputer(new ImputationsLots(autreSite.creation(), List.of(creation(autreSite, "9"))));
        lots().imputer(new ImputationsLots(ecriture, List.of(new ImputationLot(epuise.id(), new BigDecimal("-2"),
                RaisonImputation.CONGELATION, Optional.empty()))));

        // Act
        List<SoldeLot> soldes = lots().soldes(locataire, ecriture.site(), denree);

        // Assert
        assertThat(soldes).hasSize(1);
        assertThat(soldes.getFirst().lot()).isEqualTo(plein.id());
        assertThat(soldes.getFirst().peremption()).contains(JOUR);
        assertThat(soldes.getFirst().creeLe()).isEqualTo(InventaireFabrique.LE);
        assertThat(soldes.getFirst().restant()).isEqualByComparingTo("4");
    }

    @Test
    default void doitRefuserUneImputationDUnLotInconnuDuTenant() {
        // Arrange
        Lot lot = lotEcrit("1");
        Ecriture ailleurs = LotsFabrique.ecriture(InventaireFabrique.locataire(), lot.creation().site());

        // Act
        Throwable erreur = catchThrowable(() -> lots().imputer(new ImputationsLots(ailleurs, List.of(creation(lot, "1")))));

        // Assert
        assertThat(erreur).isInstanceOf(RuntimeException.class).hasMessageContaining("lot inconnu du tenant");
        assertThat(lots().restant(lot.creation().locataire(), lot.id())).isEqualByComparingTo("1");
    }

    private Lot lotEcrit(String quantite) {
        Lot lot = LotsFabrique.lot(LotsFabrique.ecriture(InventaireFabrique.locataire(), InventaireFabrique.site()),
                InventaireFabrique.denree(), InventaireFabrique.unite(), JOUR);
        lots().ajouter(lot);
        lots().imputer(new ImputationsLots(lot.creation(), List.of(creation(lot, quantite))));
        return lot;
    }

    private static ImputationLot creation(Lot lot, String quantite) {
        return new ImputationLot(lot.id(), new BigDecimal(quantite), RaisonImputation.CREATION, Optional.empty());
    }
}
