package ca.vinaitsolution.vinafoodservice.inventaire.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SerialisationInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EcritureMouvements;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EcritureTransferts;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EnvironnementEcriture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.RegistreLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.LotInsuffisant;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.StockInsuffisant;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.TransfertDejaEcrit;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueConsommationPremierPerime;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueValorisationCoutMoyenPondere;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PartLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.DenreesInventaireMemoire;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.LotRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.MouvementRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.LE;
import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Jambes d'un transfert intersite dans le journal (VF-23, VF-58 ; EF-54, ADR 0124, ADR 0134, ADR 0185) : nature TRANSFERT, une fois
 * par site ; lots désignés, hérités au bénéficiaire, restitués au retour.
 */
class EcritureTransfertsTest {

    private final LocataireId locataire = InventaireFabrique.locataire();
    private final SiteId camp = InventaireFabrique.site();
    private final SiteId cafeteria = InventaireFabrique.site();
    private final DenreeId farine = InventaireFabrique.denree();
    private final UniteId kg = InventaireFabrique.unite();
    private final MouvementRepositoryMemoire journal = new MouvementRepositoryMemoire();
    private final List<SiteId> verrous = new ArrayList<>();
    private final LotRepositoryMemoire depotLots = new LotRepositoryMemoire();
    private RegistreLots lots;
    private EcritureTransferts ecriture;

    @BeforeEach
    void preparer() {
        lots = new RegistreLots(depotLots, new PolitiqueConsommationPremierPerime(), UUID::randomUUID);
        EcritureMouvements mouvements = new EcritureMouvements(journal, new PolitiqueValorisationCoutMoyenPondere(), UUID::randomUUID, lots);
        SerialisationInventaire serialisation = new SerialisationInventaire() {
            @Override
            public <T> T sousVerrou(LocataireId verrouille, SiteId site, Supplier<T> traitement) {
                verrous.add(site);
                return traitement.get();
            }
        };
        EnvironnementEcriture environnement = new EnvironnementEcriture(serialisation, mouvements, new HorlogeReglable(LE), UUID::randomUUID);
        DenreeInventaireVue vue = new DenreeInventaireVue(farine.valeur(), "EPI-3", "Farine tout usage", true,
                new ConversionsDenree(kg, Map.of()));
        ecriture = new EcritureTransferts(new DenreesInventaireMemoire(vue), environnement);
        mouvements.ajouter(new Ecriture(locataire, camp, CHEF, LE), InventaireFabrique.entree(farine, "25", "1.80"));
    }

    @Test
    void doitSortirAuCoutMoyenPondereSousLeVerrouDeLEmetteur() {
        // Arrange
        UUID transfert = UUID.randomUUID();

        // Act
        List<EcritureTransferts.Ecrit> ecrits = ecriture.sortir(jambe(camp, transfert, "5", Optional.empty()));

        // Assert
        assertThat(ecrits).singleElement().satisfies(ecrit -> {
            assertThat(ecrit.denree()).isEqualTo(farine);
            assertThat(ecrit.quantite()).isEqualByComparingTo("5");
            assertThat(ecrit.coutUnitaire()).isEqualByComparingTo("1.80");
            assertThat(ecrit.valeur()).isEqualByComparingTo("9");
        });
        assertThat(verrous).containsExactly(camp);
        assertThat(journal.journal()).last().satisfies(mouvement -> {
            assertThat(mouvement.demande().nature()).isEqualTo(NatureMouvement.TRANSFERT);
            assertThat(mouvement.demande().quantite()).isEqualByComparingTo("-5");
            assertThat(mouvement.demande().unite()).isEqualTo(kg);
            assertThat(mouvement.demande().justification().origine()).get().satisfies(origine -> {
                assertThat(origine.type()).isEqualTo(TypeOrigine.TRANSFERT);
                assertThat(origine.id()).isEqualTo(transfert);
            });
        });
    }

    @Test
    void doitEntrerAuCoutDExpeditionChezLeBeneficiaire() {
        // Arrange
        UUID transfert = UUID.randomUUID();

        // Act
        List<EcritureTransferts.Ecrit> ecrits = ecriture.entrer(jambe(cafeteria, transfert, "4", Optional.of(q("1.80"))));

        // Assert
        assertThat(ecrits).singleElement().satisfies(ecrit -> assertThat(ecrit.valeur()).isEqualByComparingTo("7.2"));
        assertThat(verrous).containsExactly(cafeteria);
        assertThat(journal.position(locataire, cafeteria, farine).quantite()).isEqualByComparingTo("4");
    }

    @Test
    void doitRefuserUneSortieAuDelaDuStock() {
        // Arrange
        EcritureTransferts.Jambe jambe = jambe(camp, UUID.randomUUID(), "25.001", Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(StockInsuffisant.class).isThrownBy(() -> ecriture.sortir(jambe));
    }

    @Test
    void doitRefuserDEcrireDeuxFoisLaMemeJambe() {
        // Arrange
        EcritureTransferts.Jambe jambe = jambe(camp, UUID.randomUUID(), "1", Optional.empty());
        ecriture.sortir(jambe);

        // Act & Assert
        assertThatExceptionOfType(TransfertDejaEcrit.class).isThrownBy(() -> ecriture.sortir(jambe));
    }

    @Test
    void doitRefuserUneDenreeInconnue() {
        // Arrange
        EcritureTransferts.Jambe inconnue = new EcritureTransferts.Jambe(locataire, camp, provenance(UUID.randomUUID()),
                List.of(new EcritureTransferts.Ligne(InventaireFabrique.denree(), q("1"), Optional.empty())));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ecriture.sortir(inconnue))
                .extracting(ValidationEchouee::erreurs).asList().singleElement().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .isEqualTo("lignes");
    }

    @Test
    void doitRefuserUneQuantiteNulle() {
        // Arrange
        EcritureTransferts.Jambe nulle = jambe(camp, UUID.randomUUID(), "0", Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ecriture.entrer(nulle));
    }

    @Test
    void doitRefuserUneQuantiteHorsBornes() {
        // Arrange
        EcritureTransferts.Jambe excessive = jambe(cafeteria, UUID.randomUUID(), "100000000", Optional.of(q("1")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ecriture.entrer(excessive));
    }

    @Test
    void doitSortirDAbordLesLotsDesignesPuisLePremierPerime() {
        // Arrange
        Lot proche = loter("L-PROCHE", LocalDate.of(2027, 1, 5), "4");
        Lot designe = loter("L-DESIGNE", LocalDate.of(2027, 3, 1), "6");
        EcritureTransferts.Jambe jambe = new EcritureTransferts.Jambe(locataire, camp, provenance(UUID.randomUUID()),
                List.of(new EcritureTransferts.Ligne(farine, q("8"), Optional.empty(), List.of(new PartLot(designe.id(), q("5"))))));

        // Act
        List<EcritureTransferts.Ecrit> ecrits = ecriture.sortir(jambe);

        // Assert
        assertThat(ecrits).singleElement().satisfies(ecrit -> assertThat(ecrit.lots()).satisfiesExactly(
                lot -> {
                    assertThat(lot.lot()).isEqualTo(designe.id().valeur());
                    assertThat(lot.numero()).contains("L-DESIGNE");
                    assertThat(lot.peremption()).contains(LocalDate.of(2027, 3, 1));
                    assertThat(lot.quantite()).isEqualByComparingTo("5");
                },
                lot -> {
                    assertThat(lot.lot()).isEqualTo(proche.id().valeur());
                    assertThat(lot.quantite()).isEqualByComparingTo("3");
                }));
        assertThat(lots.restant(locataire, designe.id())).isEqualByComparingTo("1");
        assertThat(lots.restant(locataire, proche.id())).isEqualByComparingTo("1");
    }

    @Test
    void doitRefuserUnLotDesigneInsuffisantSousLeVerrou() {
        // Arrange
        Lot designe = loter("L-1", LocalDate.of(2027, 3, 1), "2");
        EcritureTransferts.Jambe jambe = new EcritureTransferts.Jambe(locataire, camp, provenance(UUID.randomUUID()),
                List.of(new EcritureTransferts.Ligne(farine, q("3"), Optional.empty(), List.of(new PartLot(designe.id(), q("3"))))));

        // Act & Assert
        assertThatExceptionOfType(LotInsuffisant.class).isThrownBy(() -> ecriture.sortir(jambe));
    }

    @Test
    void doitRefuserDesLotsQuiDepassentLaQuantiteDeLaLigne() {
        // Arrange
        Lot designe = loter("L-1", LocalDate.of(2027, 3, 1), "5");
        EcritureTransferts.Jambe jambe = new EcritureTransferts.Jambe(locataire, camp, provenance(UUID.randomUUID()),
                List.of(new EcritureTransferts.Ligne(farine, q("2"), Optional.empty(), List.of(new PartLot(designe.id(), q("3"))))));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ecriture.sortir(jambe));
    }

    @Test
    void doitCreerChezLeBeneficiaireDesLotsQuiHeritentDuLotDOrigine() {
        // Arrange
        Lot origine = loter("FOUR-778", LocalDate.of(2027, 2, 10), "5");
        EcritureTransferts.Jambe jambe = new EcritureTransferts.Jambe(locataire, cafeteria, provenance(UUID.randomUUID()),
                List.of(new EcritureTransferts.Ligne(farine, q("4"), Optional.of(q("1.80")), List.of(new PartLot(origine.id(), q("3"))))));

        // Act
        ecriture.entrer(jambe);

        // Assert
        assertThat(depotLots.soldes(locataire, cafeteria, farine)).singleElement().satisfies(solde -> {
            assertThat(solde.restant()).isEqualByComparingTo("3");
            assertThat(solde.peremption()).contains(LocalDate.of(2027, 2, 10));
            Lot recu = depotLots.lot(locataire, solde.lot()).orElseThrow();
            assertThat(recu.caracteristiques().numero()).contains("FOUR-778");
            assertThat(recu.caracteristiques().lieu()).isEmpty();
            assertThat(recu.parent()).contains(origine.id());
            assertThat(recu.creation().site()).isEqualTo(cafeteria);
        });
        assertThat(journal.position(locataire, cafeteria, farine).quantite()).isEqualByComparingTo("4");
    }

    @Test
    void doitRefuserUnLotDOrigineDUneAutreDenree() {
        // Arrange
        Lot autre = loterDe(InventaireFabrique.denree());
        EcritureTransferts.Jambe jambe = new EcritureTransferts.Jambe(locataire, cafeteria, provenance(UUID.randomUUID()),
                List.of(new EcritureTransferts.Ligne(farine, q("1"), Optional.of(q("1.80")), List.of(new PartLot(autre.id(), q("1"))))));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> ecriture.entrer(jambe));
    }

    @Test
    void doitRetournerALEmetteurLaQuantiteEtLaPartDeChaqueLotSorti() {
        // Arrange
        Lot lot = loter("L-1", LocalDate.of(2027, 3, 1), "6");
        UUID transfert = UUID.randomUUID();
        List<EcritureTransferts.Ecrit> sortis = ecriture.sortir(new EcritureTransferts.Jambe(locataire, camp, provenance(transfert),
                List.of(new EcritureTransferts.Ligne(farine, q("5"), Optional.empty(), List.of(new PartLot(lot.id(), q("4")))))));
        List<PartLot> parts = sortis.getFirst().lots().stream().map(sorti -> new PartLot(new LotId(sorti.lot()), sorti.quantite())).toList();
        EcritureTransferts.Jambe retour = new EcritureTransferts.Jambe(locataire, camp, provenance(transfert),
                List.of(new EcritureTransferts.Ligne(farine, q("5"), Optional.of(q("1.80")), parts)));

        // Act
        List<EcritureTransferts.Ecrit> ecrits = ecriture.retourner(retour);

        // Assert
        assertThat(parts).singleElement().satisfies(part -> assertThat(part.quantite()).isEqualByComparingTo("5"));
        assertThat(ecrits).singleElement().satisfies(ecrit -> assertThat(ecrit.valeur()).isEqualByComparingTo("9"));
        assertThat(journal.position(locataire, camp, farine).quantite()).isEqualByComparingTo("25");
        assertThat(lots.restant(locataire, lot.id())).isEqualByComparingTo("6");
        assertThat(journal.journal()).last().satisfies(mouvement -> assertThat(mouvement.demande().justification().origine())
                .contains(OrigineMouvement.retourTransfert(transfert)));
        assertThatExceptionOfType(TransfertDejaEcrit.class).isThrownBy(() -> ecriture.retourner(retour));
    }

    @Test
    void doitRetournerALEmetteurUneLigneSortieSansLotSansToucherAuxLots() {
        // Arrange
        Lot lot = loter("L-1", LocalDate.of(2027, 3, 1), "6");
        UUID transfert = UUID.randomUUID();
        EcritureTransferts.Jambe retour = new EcritureTransferts.Jambe(locataire, camp, provenance(transfert),
                List.of(new EcritureTransferts.Ligne(farine, q("2"), Optional.of(q("1.80")), List.of())));

        // Act
        List<EcritureTransferts.Ecrit> ecrits = ecriture.retourner(retour);

        // Assert
        assertThat(ecrits).singleElement().satisfies(ecrit -> assertThat(ecrit.lots()).isEmpty());
        assertThat(journal.position(locataire, camp, farine).quantite()).isEqualByComparingTo("27");
        assertThat(lots.restant(locataire, lot.id())).isEqualByComparingTo("6");
    }

    @Test
    void doitRefuserDeRestituerUnLotDUnAutreSite() {
        // Arrange
        Lot ailleurs = loterAu(cafeteria);
        EcritureTransferts.Jambe retour = new EcritureTransferts.Jambe(locataire, camp, provenance(UUID.randomUUID()),
                List.of(new EcritureTransferts.Ligne(farine, q("1"), Optional.of(q("1.80")), List.of(new PartLot(ailleurs.id(), q("1"))))));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> ecriture.retourner(retour));
    }

    @Test
    void doitRefuserDeRestituerUnLotDUneAutreDenree() {
        // Arrange
        Lot autre = loterDe(InventaireFabrique.denree());
        EcritureTransferts.Jambe retour = new EcritureTransferts.Jambe(locataire, camp, provenance(UUID.randomUUID()),
                List.of(new EcritureTransferts.Ligne(farine, q("1"), Optional.of(q("1.80")), List.of(new PartLot(autre.id(), q("1"))))));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> ecriture.retourner(retour));
    }

    private Lot loter(String numero, LocalDate peremption, String quantite) {
        Lot lot = new Lot(lots.nouvelIdentifiant(), new Ecriture(locataire, camp, CHEF, LE), farine, kg,
                new CaracteristiquesLot(Optional.of(peremption), Optional.of(numero), Optional.empty()), Optional.empty(), Optional.empty());
        lots.creer(lot, q(quantite), Optional.empty());
        return lot;
    }

    private Lot loterDe(DenreeId denree) {
        Lot lot = new Lot(lots.nouvelIdentifiant(), new Ecriture(locataire, camp, CHEF, LE), denree, kg,
                new CaracteristiquesLot(Optional.of(LocalDate.of(2027, 1, 1)), Optional.empty(), Optional.empty()), Optional.empty(),
                Optional.empty());
        lots.creer(lot, q("1"), Optional.empty());
        return lot;
    }

    private Lot loterAu(SiteId site) {
        Lot lot = new Lot(lots.nouvelIdentifiant(), new Ecriture(locataire, site, CHEF, LE), farine, kg,
                new CaracteristiquesLot(Optional.of(LocalDate.of(2027, 1, 1)), Optional.empty(), Optional.empty()), Optional.empty(),
                Optional.empty());
        lots.creer(lot, q("1"), Optional.empty());
        return lot;
    }

    private EcritureTransferts.Jambe jambe(SiteId site, UUID transfert, String quantite, Optional<java.math.BigDecimal> cout) {
        return new EcritureTransferts.Jambe(locataire, site, provenance(transfert),
                List.of(new EcritureTransferts.Ligne(farine, q(quantite), cout)));
    }

    private static EcritureTransferts.Provenance provenance(UUID transfert) {
        return new EcritureTransferts.Provenance(transfert, CHEF, LE);
    }
}
