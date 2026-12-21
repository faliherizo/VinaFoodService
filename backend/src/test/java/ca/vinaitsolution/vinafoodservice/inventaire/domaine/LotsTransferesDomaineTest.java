package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.LotInsuffisant;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueConsommationDesignee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueConsommationLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueConsommationPremierPerime;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PartLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RaisonImputation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Lots dans les transferts (VF-58, EF-34 ; ADR 0185) : lots désignés d'abord, lot hérité au bénéficiaire, origine du retour. */
class LotsTransferesDomaineTest {

    private static final Instant LE = InventaireFabrique.LE;

    private final MouvementId mouvement = new MouvementId(UUID.randomUUID());
    private final PolitiqueConsommationLots premierPerime = new PolitiqueConsommationPremierPerime();

    @Test
    void doitConsommerLesLotsDesignesPuisLaPolitiqueSurLeReste() {
        // Arrange
        SoldeLot proche = solde(LocalDate.of(2027, 1, 5), "4");
        SoldeLot designe = solde(LocalDate.of(2027, 3, 1), "6");
        PolitiqueConsommationDesignee consommation = new PolitiqueConsommationDesignee(List.of(new PartLot(designe.lot(), q("5"))), premierPerime);

        // Act
        List<ImputationLot> imputations = consommation.consommer(q("10"), List.of(proche, designe), mouvement);

        // Assert
        assertThat(imputations).containsExactly(
                new ImputationLot(designe.lot(), q("-5"), RaisonImputation.MOUVEMENT, Optional.of(mouvement)),
                new ImputationLot(proche.lot(), q("-4"), RaisonImputation.MOUVEMENT, Optional.of(mouvement)),
                new ImputationLot(designe.lot(), q("-1"), RaisonImputation.MOUVEMENT, Optional.of(mouvement)));
    }

    @Test
    void doitSArreterAuxLotsDesignesQuandIlsCouvrentLaSortie() {
        // Arrange
        SoldeLot designe = solde(LocalDate.of(2027, 3, 1), "6");
        List<BigDecimal> demandesALaSuite = new ArrayList<>();
        PolitiqueConsommationLots espion = (quantite, lots, origine) -> {
            demandesALaSuite.add(quantite);
            return List.of();
        };

        // Act
        List<ImputationLot> imputations = new PolitiqueConsommationDesignee(List.of(new PartLot(designe.lot(), q("6"))), espion)
                .consommer(q("6"), List.of(designe), mouvement);

        // Assert
        assertThat(imputations).singleElement().extracting(ImputationLot::quantite).isEqualTo(q("-6"));
        assertThat(demandesALaSuite).isEmpty();
    }

    @Test
    void doitSuivreLaPolitiqueSeuleSansDesignation() {
        // Arrange
        SoldeLot lot = solde(LocalDate.of(2027, 3, 1), "6");

        // Act
        List<ImputationLot> imputations = new PolitiqueConsommationDesignee(List.of(), premierPerime).consommer(q("2"), List.of(lot), mouvement);

        // Assert
        assertThat(imputations).singleElement().extracting(ImputationLot::quantite).isEqualTo(q("-2"));
    }

    @Test
    void doitRefuserUnLotDesigneInsuffisant() {
        // Arrange
        SoldeLot lot = solde(LocalDate.of(2027, 3, 1), "2");
        PolitiqueConsommationDesignee insuffisant = new PolitiqueConsommationDesignee(List.of(new PartLot(lot.lot(), q("3"))),
                premierPerime);
        List<SoldeLot> soldes = List.of(lot);

        // Act & Assert
        assertThatExceptionOfType(LotInsuffisant.class).isThrownBy(() -> insuffisant.consommer(q("3"), soldes, mouvement))
                .extracting(LotInsuffisant::code).isEqualTo(LotInsuffisant.CODE);
    }

    @Test
    void doitRefuserUnLotDesigneAbsentDuStock() {
        // Arrange
        PolitiqueConsommationDesignee absent = new PolitiqueConsommationDesignee(List.of(new PartLot(new LotId(UUID.randomUUID()),
                q("1"))), premierPerime);
        List<SoldeLot> soldes = List.of(solde(LocalDate.of(2027, 3, 1), "2"));

        // Act & Assert
        assertThatExceptionOfType(LotInsuffisant.class).isThrownBy(() -> absent.consommer(q("3"), soldes, mouvement));
    }

    @Test
    void doitRefuserDesLotsDesignesQuiDepassentLaSortie() {
        // Arrange
        SoldeLot lot = solde(LocalDate.of(2027, 3, 1), "9");
        PolitiqueConsommationDesignee consommation = new PolitiqueConsommationDesignee(List.of(new PartLot(lot.lot(), q("4"))), premierPerime);
        List<SoldeLot> soldes = List.of(lot);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> consommation.consommer(q("3"), soldes, mouvement));
    }

    @Test
    void doitRefuserUnLotDesigneDeuxFois() {
        // Arrange
        LotId lot = new LotId(UUID.randomUUID());
        List<PartLot> doublon = List.of(new PartLot(lot, q("1")), new PartLot(lot, q("2")));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PolitiqueConsommationDesignee(doublon, premierPerime));
    }

    @Test
    void doitRefuserUnePartDeLotNulleOuNegative() {
        // Arrange
        LotId lot = new LotId(UUID.randomUUID());
        BigDecimal nulle = q("0");

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PartLot(lot, nulle));
    }

    @Test
    void doitTransfererUnLotEnGardantNumeroPeremptionEtCongelation() {
        // Arrange
        Ecriture emetteur = LotsFabrique.ecriture(InventaireFabrique.locataire(), InventaireFabrique.site());
        Lot origine = new Lot(LotsFabrique.lotId(), emetteur, InventaireFabrique.denree(), InventaireFabrique.unite(),
                new CaracteristiquesLot(Optional.of(LocalDate.of(2027, 6, 1)), Optional.of("FOUR-12"), Optional.of(LotsFabrique.lieu())),
                Optional.of(LocalDate.of(2026, 12, 1)), Optional.empty());
        Ecriture reception = LotsFabrique.ecriture(emetteur.locataire(), InventaireFabrique.site());
        LotId nouveau = LotsFabrique.lotId();

        // Act
        Lot recu = origine.transferer(nouveau, reception);

        // Assert
        assertThat(recu.id()).isEqualTo(nouveau);
        assertThat(recu.creation()).isEqualTo(reception);
        assertThat(recu.denree()).isEqualTo(origine.denree());
        assertThat(recu.unite()).isEqualTo(origine.unite());
        assertThat(recu.caracteristiques()).isEqualTo(new CaracteristiquesLot(Optional.of(LocalDate.of(2027, 6, 1)),
                Optional.of("FOUR-12"), Optional.empty()));
        assertThat(recu.congeleLe()).contains(LocalDate.of(2026, 12, 1));
        assertThat(recu.parent()).contains(origine.id());
    }

    @Test
    void doitDeriverUneOrigineDeRetourStableEtDistincteDeLaSortie() {
        // Arrange
        UUID transfert = UUID.randomUUID();

        // Act
        OrigineMouvement retour = OrigineMouvement.retourTransfert(transfert);

        // Assert
        assertThat(retour.type()).isEqualTo(TypeOrigine.TRANSFERT);
        assertThat(retour).isEqualTo(OrigineMouvement.retourTransfert(transfert));
        assertThat(retour.id()).isNotEqualTo(transfert);
        assertThat(retour).isNotEqualTo(OrigineMouvement.retourTransfert(UUID.randomUUID()));
    }

    private static SoldeLot solde(LocalDate peremption, String restant) {
        return new SoldeLot(new LotId(UUID.randomUUID()), Optional.of(peremption), LE, q(restant));
    }
}
