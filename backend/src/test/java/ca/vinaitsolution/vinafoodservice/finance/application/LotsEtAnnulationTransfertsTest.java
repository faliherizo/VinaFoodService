package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.AnnulerTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.EnvoyerTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RecevoirTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ReferencesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StocksTransfert;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireTransfertRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerLotsTransferablesRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.VerificationEnvoi;
import ca.vinaitsolution.vinafoodservice.finance.application.service.VerificationLotsDesignes;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LotStockVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ObjetFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.TransfertAnnule;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransfertIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BancFinance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.GERANT;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Lots désignés à l'envoi, lots reçus au bénéficiaire, lots du site émetteur, annulation d'un transfert en transit (VF-58, EF-54,
 * EF-34 ; ADR 0185).
 */
class LotsEtAnnulationTransfertsTest {

    private final BancFinance banc = new BancFinance();
    private SiteFinanceVue camp;
    private SiteFinanceVue cafeteria;
    private ObjetFinanceVue farine;
    private ObjetFinanceVue saute;
    private UUID typeDenrees;
    private LotStockVue lot;

    @BeforeEach
    void preparer() {
        camp = banc.sources.site("CAMP", true);
        cafeteria = banc.sources.site("CAF", true);
        farine = banc.sources.denree("Farine tout usage", true);
        saute = banc.sources.mets("Sauté", true);
        typeDenrees = banc.sources.designer(ReferencesFinance.ROLE_TYPES_CHARGE, "TRANSFERT_DENREES", true).id();
        banc.sources.stocker(camp.id(), farine.id(), "25", "1.80");
        banc.sources.chiffrer(saute.id(), "0.79", false);
        lot = banc.sources.loter(camp.id(), farine.id(), "FOUR-778", "6");
    }

    @Test
    void doitSortirLesLotsDesignesEtGarderLeurTracabilite() {
        // Arrange
        EnvoyerTransfertCommande.Ligne ligne = ligne(farine.id(), "5", designe(lot.lot(), "4"));

        // Act
        UUID transfert = envoyer("DENREES", ligne);

        // Assert
        assertThat(banc.sources.sorties()).singleElement().satisfies(sortie -> assertThat(sortie.lignes()).singleElement()
                .satisfies(ligneSortie -> assertThat(ligneSortie.lots()).containsExactly(new StocksTransfert.PartLot(lot.lot(), q("4")))));
        TransfertDetailVue detail = banc.lire().traiter(new LireTransfertRequete(banc.locataire, new TransfertId(transfert)))
                .orElseThrow();
        assertThat(detail.lignes()).singleElement().satisfies(lue -> assertThat(lue.lots()).singleElement().satisfies(sorti -> {
            assertThat(sorti.numero()).contains("FOUR-778");
            assertThat(sorti.quantite()).isEqualByComparingTo("4");
        }));
    }

    @Test
    void doitRefuserChampParChampDesLotsInvalides() {
        // Arrange
        UUID absent = UUID.randomUUID();
        EnvoyerTransfertCommande commande = commande("DENREES", ligne(farine.id(), "5", designe(lot.lot(), "7"),
                new EnvoyerTransfertCommande.LotDesigne(Optional.of(lot.lot()), Optional.of(q("1"))),
                new EnvoyerTransfertCommande.LotDesigne(Optional.empty(), Optional.of(q("0"))), designe(absent, "1")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.envoyer().traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ() + "="
                        + ((ErreurChamp) erreur).code())
                .containsExactlyInAnyOrder("lignes[0].lots[1].lotId=" + VerificationLotsDesignes.LOT_INVALIDE,
                        "lignes[0].lots[2].lotId=" + VerificationLotsDesignes.LOT_INVALIDE,
                        "lignes[0].lots[2].quantite=" + VerificationEnvoi.QUANTITE_INVALIDE,
                        "lignes[0].lots=" + VerificationLotsDesignes.LOTS_EXCEDENT);
    }

    @Test
    void doitRefuserUnLotQuiNEstPlusEnStockPourLaQuantiteDesignee() {
        // Arrange
        EnvoyerTransfertCommande commande = commande("DENREES", ligne(farine.id(), "10", designe(lot.lot(), "6.5"),
                designe(UUID.randomUUID(), "1")));

        // Act
        Throwable erreur = catchThrowable(() -> banc.envoyer().traiter(commande));

        // Assert
        assertThat(erreur).isInstanceOf(ValidationEchouee.class);
        assertThat(((ValidationEchouee) erreur).erreurs()).extracting(ErreurChamp::champ)
                .containsExactly("lignes[0].lots[0].quantite", "lignes[0].lots[1].quantite");
        assertThat(banc.sources.sorties()).isEmpty();
    }

    @Test
    void doitRefuserDesLotsPourDesMets() {
        // Arrange
        EnvoyerTransfertCommande mets = commande("PRODUCTION_CENTRALISEE", ligne(saute.id(), "10", designe(lot.lot(), "1")));

        // Act
        Throwable erreur = catchThrowable(() -> banc.envoyer().traiter(mets));

        // Assert
        assertThat(erreur).isInstanceOf(ValidationEchouee.class);
        assertThat(((ValidationEchouee) erreur).erreurs()).extracting(ErreurChamp::code).containsExactly(VerificationLotsDesignes.LOTS_INVALIDES);
    }

    @Test
    void doitRefuserPlusDeLotsQueLeMaximumParLigne() {
        // Arrange
        EnvoyerTransfertCommande.LotDesigne[] tropDeLots = IntStream.rangeClosed(0, VerificationLotsDesignes.LOTS_MAX)
                .mapToObj(rang -> designe(UUID.randomUUID(), "0.001")).toArray(EnvoyerTransfertCommande.LotDesigne[]::new);
        EnvoyerTransfertCommande trop = commande("DENREES", ligne(farine.id(), "5", tropDeLots));

        // Act
        Throwable erreur = catchThrowable(() -> banc.envoyer().traiter(trop));

        // Assert
        assertThat(erreur).isInstanceOf(ValidationEchouee.class);
        assertThat(((ValidationEchouee) erreur).erreurs()).extracting(ErreurChamp::champ).containsExactly("lignes[0].lots");
    }

    @Test
    void doitEntrerAuBeneficiaireLesLotsRecusDansLOrdreDeLaSortie() {
        // Arrange
        UUID transfert = envoyer("DENREES", ligne(farine.id(), "5", designe(lot.lot(), "4")));

        // Act
        banc.recevoir().traiter(new RecevoirTransfertCommande(banc.locataire, new TransfertId(transfert),
                new RecevoirTransfertCommande.Reception(List.of(Optional.of(q("3"))), Optional.of("Sac percé")), VersionAgregat.INITIALE,
                GERANT));

        // Assert
        assertThat(banc.sources.entrees()).singleElement().satisfies(entree -> assertThat(entree.lignes()).containsExactly(
                new StocksTransfert.LigneStock(farine.id(), q("3"), Optional.of(q("1.80")), List.of(new StocksTransfert.PartLot(lot.lot(),
                        q("3"))))));
    }

    @Test
    void doitAnnulerUnTransfertEnTransitEtRetournerSesLotsALEmetteur() {
        // Arrange
        UUID transfert = envoyer("DENREES", ligne(farine.id(), "5", designe(lot.lot(), "4")));

        // Act
        VersionEnregistreeVue version = banc.annuler().traiter(annulation(transfert, Optional.of("Camion en panne"), CHEF));

        // Assert
        assertThat(version.version()).isEqualTo(1);
        assertThat(banc.sources.retours()).singleElement().satisfies(retour -> {
            assertThat(retour.site().valeur()).isEqualTo(camp.id());
            assertThat(retour.acte().par()).isEqualTo(CHEF);
            assertThat(retour.lignes()).containsExactly(new StocksTransfert.LigneStock(farine.id(), q("5"), Optional.of(q("1.80")),
                    List.of(new StocksTransfert.PartLot(lot.lot(), q("4")))));
        });
        TransfertDetailVue detail = banc.registres.transfert(banc.locataire, new TransfertId(transfert)).orElseThrow();
        assertThat(detail.transfert().description().etat()).isEqualTo("ANNULE");
        assertThat(detail.charge()).isEmpty();
        assertThat(detail.actes().annulation().motif()).contains("Camion en panne");
        assertThat(detail.actes().annulation().acte()).hasValueSatisfying(acte -> assertThat(acte.par()).isEqualTo(CHEF.sujet()));
        assertThat(banc.evenements).singleElement().isInstanceOfSatisfying(TransfertAnnule.class, annule -> {
            assertThat(annule.transfert()).isEqualTo(transfert);
            assertThat(annule.sites().emetteur()).isEqualTo(camp.id());
            assertThat(annule.sites().beneficiaire()).isEqualTo(cafeteria.id());
            assertThat(annule.valeur()).isEqualByComparingTo("9.00");
        });
    }

    @Test
    void doitLaisserLeBeneficiaireRefuserALArriveeSansToucherDInventairePourDesMets() {
        // Arrange
        UUID transfert = envoyer("PRODUCTION_CENTRALISEE", ligne(saute.id(), "10"));
        banc.restreindre(PermissionFinance.TRANSFERER.code(), cafeteria.id());

        // Act
        banc.annuler().traiter(annulation(transfert, Optional.of("Mets arrivés tièdes"), GERANT));

        // Assert
        assertThat(banc.sources.retours()).isEmpty();
        assertThat(banc.registres.transfert(banc.locataire, new TransfertId(transfert)).orElseThrow().transfert().description().etat())
                .isEqualTo("ANNULE");
    }

    @Test
    void doitTaireLAnnulationAUnePersonneHorsDesDeuxSites() {
        // Arrange
        UUID transfert = envoyer("DENREES", ligne(farine.id(), "5"));
        banc.restreindre(PermissionFinance.TRANSFERER.code(), UUID.randomUUID());
        AnnulerTransfertCommande commande = annulation(transfert, Optional.of("Erreur"), CHEF);

        // Act
        Throwable erreur = catchThrowable(() -> banc.annuler().traiter(commande));

        // Assert
        assertThat(erreur).isInstanceOf(TransfertIntrouvable.class);
        assertThat(banc.sources.retours()).isEmpty();
    }

    @Test
    void doitExigerLeMotifDeLAnnulation() {
        // Arrange
        UUID transfert = envoyer("DENREES", ligne(farine.id(), "5"));
        AnnulerTransfertCommande sansMotif = annulation(transfert, Optional.of("  "), CHEF);

        // Act
        Throwable erreur = catchThrowable(() -> banc.annuler().traiter(sansMotif));

        // Assert
        assertThat(erreur).isInstanceOf(ValidationEchouee.class);
        assertThat(banc.sources.retours()).isEmpty();
    }

    @Test
    void doitRefuserDAnnulerUnTransfertDejaRecu() {
        // Arrange
        UUID transfert = envoyer("DENREES", ligne(farine.id(), "5"));
        banc.recevoir().traiter(new RecevoirTransfertCommande(banc.locataire, new TransfertId(transfert),
                new RecevoirTransfertCommande.Reception(List.of(Optional.of(q("5"))), Optional.empty()), VersionAgregat.INITIALE, GERANT));
        AnnulerTransfertCommande tardive = new AnnulerTransfertCommande(banc.locataire, new TransfertId(transfert), Optional.of("Trop tard"),
                new VersionAgregat(1), CHEF);

        // Act
        Throwable erreur = catchThrowable(() -> banc.annuler().traiter(tardive));

        // Assert
        assertThat(erreur).isInstanceOf(TransitionInvalide.class);
        assertThat(banc.sources.retours()).isEmpty();
    }

    @Test
    void doitListerLesLotsDuSiteEmetteurDansLaPortee() {
        // Arrange
        ListerLotsTransferablesRequete requete = new ListerLotsTransferablesRequete(banc.locataire, Optional.of(camp.id()),
                Optional.of(farine.id()));

        // Act
        List<LotStockVue> lots = banc.listerLots().traiter(requete);

        // Assert
        assertThat(lots).containsExactly(lot);
    }

    @Test
    void doitExigerLeSiteEtLaDenreeDesLotsLus() {
        // Arrange
        ListerLotsTransferablesRequete vide = new ListerLotsTransferablesRequete(banc.locataire, Optional.empty(), Optional.empty());

        // Act
        Throwable erreur = catchThrowable(() -> banc.listerLots().traiter(vide));

        // Assert
        assertThat(erreur).isInstanceOf(ValidationEchouee.class);
        assertThat(((ValidationEchouee) erreur).erreurs()).extracting(ErreurChamp::champ).containsExactly("siteId", "denreeId");
    }

    @Test
    void doitTaireLesLotsDUnSiteInconnu() {
        // Arrange
        ListerLotsTransferablesRequete inconnu = new ListerLotsTransferablesRequete(banc.locataire, Optional.of(UUID.randomUUID()),
                Optional.of(farine.id()));

        // Act
        Throwable erreur = catchThrowable(() -> banc.listerLots().traiter(inconnu));

        // Assert
        assertThat(erreur).isInstanceOf(SiteIntrouvable.class);
    }

    @Test
    void doitTaireLesLotsDUnSiteHorsDeLaPorteeDEnvoi() {
        // Arrange
        banc.restreindre(PermissionFinance.TRANSFERER.code(), cafeteria.id());
        ListerLotsTransferablesRequete horsPortee = new ListerLotsTransferablesRequete(banc.locataire, Optional.of(camp.id()),
                Optional.of(farine.id()));

        // Act
        Throwable erreur = catchThrowable(() -> banc.listerLots().traiter(horsPortee));

        // Assert
        assertThat(erreur).isInstanceOf(SiteIntrouvable.class);
    }

    private UUID envoyer(String nature, EnvoyerTransfertCommande.Ligne ligne) {
        return banc.envoyer().traiter(commande(nature, ligne)).id();
    }

    private EnvoyerTransfertCommande commande(String nature, EnvoyerTransfertCommande.Ligne ligne) {
        return new EnvoyerTransfertCommande(banc.locataire, new EnvoyerTransfertCommande.Entete(Optional.of(nature), Optional.of(camp.id()),
                Optional.of(cafeteria.id()), Optional.of(typeDenrees)), List.of(ligne), CHEF);
    }

    private AnnulerTransfertCommande annulation(UUID transfert, Optional<String> motif, Acteur auteur) {
        return new AnnulerTransfertCommande(banc.locataire, new TransfertId(transfert), motif, VersionAgregat.INITIALE, auteur);
    }

    private static EnvoyerTransfertCommande.Ligne ligne(UUID objet, String quantite, EnvoyerTransfertCommande.LotDesigne... lots) {
        return new EnvoyerTransfertCommande.Ligne(Optional.of(objet), Optional.of(new BigDecimal(quantite)), List.of(lots));
    }

    private static EnvoyerTransfertCommande.LotDesigne designe(UUID lot, String quantite) {
        return new EnvoyerTransfertCommande.LotDesigne(Optional.of(lot), Optional.of(new BigDecimal(quantite)));
    }
}
