package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ParametresFinanceLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TransfertLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ChargeInterne;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosTransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresFinanceRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ChargeInterneId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LotTransfere;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SortieLigne;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.CONSEILLER;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.GERANT;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.LE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.ligne;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.modification;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Contrat des ports du module finance, exécuté contre la doublure et contre PostgreSQL (LSP ; VF-23, EF-54). */
public interface RegistresFinanceContrat {

    TransfertRepository transferts();

    NumerosTransfertRepository numeros();

    ParametresFinanceRepository parametres();

    TransfertLecture lecture();

    ParametresFinanceLecture lectureParametres();

    @Test
    default void doitRelireUnTransfertEnvoyeDansSonSeulTenant() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        TransfertIntersite transfert = FinanceFabrique.enTransit(locataire, FinanceFabrique.itineraire());

        // Act
        transferts().ajouter(transfert);

        // Assert
        assertThat(transferts().charger(locataire, transfert.id())).get().satisfies(relu -> {
            assertThat(relu.entete()).isEqualTo(transfert.entete());
            assertThat(relu.etat()).isEqualTo(EtatTransfert.EN_TRANSIT);
            assertThat(relu.envoi()).isEqualTo(transfert.envoi());
            assertThat(relu.suivi().expedieLe()).contains(LE);
            assertThat(relu.revision().version()).isEqualTo(VersionAgregat.INITIALE);
            assertThat(relu.lignes()).singleElement().satisfies(ligne -> {
                assertThat(ligne.objet()).isEqualTo(transfert.lignes().getFirst().objet());
                assertThat(ligne.quantite().valeur()).isEqualByComparingTo("5");
                assertThat(ligne.valorisation().coutUnitaire()).isEqualByComparingTo("1.80");
                assertThat(ligne.valorisation().valeur()).isEqualByComparingTo("9.00");
                assertThat(ligne.quantiteRecue()).isEmpty();
            });
        });
        assertThat(transferts().charger(FinanceFabrique.locataire(), transfert.id())).isEmpty();
        assertThat(lecture().transfert(FinanceFabrique.locataire(), transfert.id())).isEmpty();
    }

    @Test
    default void doitEnregistrerLaReceptionEtSaChargeInterneALaVersionLue() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        TransfertIntersite transfert = FinanceFabrique.enTransit(locataire, FinanceFabrique.itineraire());
        transferts().ajouter(transfert);
        TransfertIntersite charge = transferts().charger(locataire, transfert.id()).orElseThrow();
        ChargeInterne inscrite = charge.recevoir(new TransfertIntersite.ReceptionSaisie(List.of(new Quantite(q("4"))),
                Optional.of(new Motif("Sac percé"))), modification(0, GERANT), new ChargeInterneId(UUID.randomUUID()));

        // Act
        transferts().enregistrer(charge, VersionAgregat.INITIALE, Optional.of(inscrite));

        // Assert
        TransfertDetailVue detail = lecture().transfert(locataire, transfert.id()).orElseThrow();
        assertThat(detail.version()).isEqualTo(1);
        assertThat(detail.transfert().description().etat()).isEqualTo("RECU");
        assertThat(detail.transfert().montants().valeur()).isEqualByComparingTo("9.00");
        assertThat(detail.transfert().montants().chargeInterne()).hasValueSatisfying(montant -> assertThat(montant).isEqualByComparingTo("7.20"));
        assertThat(detail.charge()).hasValueSatisfying(vue -> {
            assertThat(vue.id()).isEqualTo(inscrite.id().valeur());
            assertThat(vue.typeChargeId()).isEqualTo(transfert.entete().typeCharge().valeur());
            assertThat(vue.inscriteLe()).isEqualTo(inscrite.inscrite().le());
        });
        assertThat(detail.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.quantites().recue()).hasValueSatisfying(recue -> assertThat(recue).isEqualByComparingTo("4"));
            assertThat(ligne.valeurs().coutUnitaire()).isEqualByComparingTo("1.80");
        });
        assertThat(detail.actes().envoi().par()).isEqualTo(CHEF.sujet());
        assertThat(detail.actes().reception()).hasValueSatisfying(acte -> assertThat(acte.par()).isEqualTo(GERANT.sujet()));
        assertThat(detail.actes().motifEcart()).contains("Sac percé");
        assertThat(detail.actes().decision()).isEmpty();
        assertThat(transferts().charger(locataire, transfert.id())).get().satisfies(relu -> {
            assertThat(relu.suivi().reception()).get().extracting(TransfertIntersite.Reception::motifEcart)
                    .isEqualTo(Optional.of(new Motif("Sac percé")));
            assertThat(relu.lignes().getFirst().quantiteRecue()).hasValueSatisfying(recue -> assertThat(recue.valeur())
                    .isEqualByComparingTo("4"));
        });
    }

    /** Quantités à trois décimales, l'échelle des colonnes : un lot relu est égal au lot écrit. */
    @Test
    default void doitRelireLesLotsSortisAvecLeurTracabiliteDansLeurSeulTenant() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        TransfertIntersite transfert = FinanceFabrique.transfert(locataire, FinanceFabrique.itineraire(), SeuilApprobation.AUCUN,
                List.of(ligne(1, "5", "1.80")));
        LotTransfere congele = new LotTransfere(UUID.randomUUID(), new LotTransfere.Tracabilite(Optional.of("F-1042"),
                Optional.of(LocalDate.parse("2027-01-15")), Optional.of(LocalDate.parse("2026-12-01"))), new Quantite(q("3.000")));
        LotTransfere anonyme = new LotTransfere(UUID.randomUUID(), LotTransfere.Tracabilite.INCONNUE, new Quantite(q("2.000")));
        transfert.expedier(List.of(new SortieLigne(Valorisation.de(q("5"), q("1.80")), List.of(congele, anonyme))), LE);

        // Act
        transferts().ajouter(transfert);

        // Assert
        assertThat(transferts().charger(locataire, transfert.id())).get()
                .satisfies(relu -> assertThat(relu.lignes().getFirst().lots()).containsExactly(congele, anonyme));
        assertThat(lecture().transfert(locataire, transfert.id()).orElseThrow().lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.lots()).extracting(lot -> lot.lot()).containsExactly(congele.lot(), anonyme.lot());
            assertThat(ligne.lots().getFirst().numero()).contains("F-1042");
            assertThat(ligne.lots().getFirst().peremption()).contains(LocalDate.parse("2027-01-15"));
            assertThat(ligne.lots().getFirst().congeleLe()).contains(LocalDate.parse("2026-12-01"));
            assertThat(ligne.lots().getFirst().quantite()).isEqualByComparingTo("3");
            assertThat(ligne.lots().getLast().numero()).isEmpty();
        });
        assertThat(transferts().charger(FinanceFabrique.locataire(), transfert.id())).isEmpty();
    }

    @Test
    default void doitEnregistrerLAnnulationEnTransitAvecSonMotifEtGarderSesLots() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        TransfertIntersite transfert = FinanceFabrique.transfert(locataire, FinanceFabrique.itineraire(), SeuilApprobation.AUCUN,
                List.of(ligne(1, "5", "1.80")));
        LotTransfere lot = new LotTransfere(UUID.randomUUID(), LotTransfere.Tracabilite.INCONNUE, new Quantite(q("5.000")));
        transfert.expedier(List.of(new SortieLigne(Valorisation.de(q("5"), q("1.80")), List.of(lot))), LE);
        transferts().ajouter(transfert);
        TransfertIntersite charge = transferts().charger(locataire, transfert.id()).orElseThrow();
        charge.annuler(new Motif("Camion en panne"), modification(0, CHEF));

        // Act
        transferts().enregistrer(charge, VersionAgregat.INITIALE, Optional.empty());

        // Assert
        TransfertDetailVue detail = lecture().transfert(locataire, transfert.id()).orElseThrow();
        assertThat(detail.version()).isEqualTo(1);
        assertThat(detail.transfert().description().etat()).isEqualTo("ANNULE");
        assertThat(detail.transfert().montants().chargeInterne()).isEmpty();
        assertThat(detail.charge()).isEmpty();
        assertThat(detail.actes().annulation().motif()).contains("Camion en panne");
        assertThat(detail.actes().annulation().acte()).hasValueSatisfying(acte -> assertThat(acte.par()).isEqualTo(CHEF.sujet()));
        assertThat(detail.actes().reception()).isEmpty();
        assertThat(transferts().charger(locataire, transfert.id())).get().satisfies(relu -> {
            assertThat(relu.etat()).isEqualTo(EtatTransfert.ANNULE);
            assertThat(relu.suivi().annulation()).hasValueSatisfying(annulation -> {
                assertThat(annulation.motif()).isEqualTo(new Motif("Camion en panne"));
                assertThat(annulation.acte().par()).isEqualTo(CHEF);
            });
            assertThat(relu.lignes().getFirst().lots()).containsExactly(lot);
        });
    }

    @Test
    default void doitRefuserUneEcritureSurUneVersionPerimeeEnNommantLAuteurCourant() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        TransfertIntersite transfert = FinanceFabrique.transfert(locataire, FinanceFabrique.itineraire(), FinanceFabrique.seuil("1"),
                List.of(ligne(1, "5", "1.80")));
        transferts().ajouter(transfert);
        TransfertIntersite premier = transferts().charger(locataire, transfert.id()).orElseThrow();
        premier.refuser(new Motif("Budget atteint"), modification(0, CONSEILLER));
        transferts().enregistrer(premier, VersionAgregat.INITIALE, Optional.empty());
        TransfertIntersite second = transferts().charger(locataire, transfert.id()).orElseThrow();
        VersionAgregat perimee = VersionAgregat.INITIALE;

        // Act
        Throwable refus = catchThrowable(() -> transferts().enregistrer(second, perimee, Optional.empty()));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(lecture().transfert(locataire, transfert.id())).get().satisfies(detail -> {
            assertThat(detail.transfert().description().etat()).isEqualTo("REFUSE");
            assertThat(detail.actes().motifRefus()).contains("Budget atteint");
            assertThat(detail.actes().decision()).hasValueSatisfying(acte -> assertThat(acte.par()).isEqualTo(CONSEILLER.sujet()));
            assertThat(detail.transfert().montants().chargeInterne()).isEmpty();
            assertThat(detail.charge()).isEmpty();
        });
    }

    @Test
    default void doitListerLesTransfertsSelonLeSensDuSiteDuPlusRecent() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        Itineraire aller = FinanceFabrique.itineraire();
        Itineraire retour = new Itineraire(aller.beneficiaire(), aller.emetteur());
        TransfertIntersite ancien = FinanceFabrique.enTransit(locataire, aller);
        TransfertIntersite aApprouver = FinanceFabrique.transfert(new FinanceFabrique.Numerote(locataire, 2), aller,
                FinanceFabrique.seuil("1"), List.of(ligne(1, "5", "1.80"), ligne(2, "2", "3")));
        TransfertIntersite recu = FinanceFabrique.enTransit(new FinanceFabrique.Numerote(locataire, 3), retour);
        List.of(ancien, aApprouver, recu).forEach(transferts()::ajouter);
        CriteresTransferts envoyes = new CriteresTransferts(aller.emetteur(), CriteresTransferts.Sens.ENVOYES);

        // Act
        Page<TransfertVue> page = lecture().transferts(locataire, envoyes, new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(TransfertVue::id).containsExactlyInAnyOrder(ancien.id().valeur(), aApprouver.id().valeur());
        assertThat(page.elements()).filteredOn(vue -> vue.id().equals(aApprouver.id().valeur())).singleElement().satisfies(vue -> {
            assertThat(vue.description().contenu().nombreLignes()).isEqualTo(2);
            assertThat(vue.description().contenu().premierObjet()).isEqualTo("Farine tout usage");
            assertThat(vue.description().contenu().premiereQuantite()).isEqualByComparingTo("5");
            assertThat(vue.description().contenu().premiereUniteId()).isEqualTo(aApprouver.lignes().getFirst().objet().uniteId());
            assertThat(vue.montants().valeur()).isEqualByComparingTo("15.00");
            assertThat(vue.envoyeLe()).isEqualTo(LE);
            assertThat(vue.numero()).isEqualTo("T-2026-0002");
            assertThat(vue.description().nature()).isEqualTo("DENREES");
            assertThat(vue.description().siteEmetteurId()).isEqualTo(aller.emetteur().valeur());
            assertThat(vue.description().siteBeneficiaireId()).isEqualTo(aller.beneficiaire().valeur());
            assertThat(vue.description().typeChargeId()).isEqualTo(aApprouver.entete().typeCharge().valeur());
        });
        assertThat(lecture().transferts(locataire, new CriteresTransferts(aller.emetteur(), CriteresTransferts.Sens.A_APPROUVER),
                new Pagination(1, 20)).elements()).extracting(TransfertVue::id).containsExactly(aApprouver.id().valeur());
        assertThat(lecture().transferts(locataire, new CriteresTransferts(aller.emetteur(), CriteresTransferts.Sens.RECUS),
                new Pagination(1, 20)).elements()).extracting(TransfertVue::id).containsExactly(recu.id().valeur());
        assertThat(lecture().transferts(locataire, envoyes, new Pagination(2, 1))).satisfies(seconde -> {
            assertThat(seconde.elements()).hasSize(1);
            assertThat(seconde.total()).isEqualTo(2);
        });
        assertThat(lecture().transferts(FinanceFabrique.locataire(), envoyes, new Pagination(1, 20)).total()).isZero();
    }

    @Test
    default void doitNumeroterSansTrouParTenantEtParAnnee() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        numeros().prochain(locataire, 2026);

        // Act
        int second = numeros().prochain(locataire, 2026);

        // Assert
        assertThat(second).isEqualTo(2);
        assertThat(numeros().prochain(locataire, 2027)).isEqualTo(1);
        assertThat(numeros().prochain(FinanceFabrique.locataire(), 2026)).isEqualTo(1);
    }

    @Test
    default void doitInscrirePuisRemplacerLesParametresALaVersionLue() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        ParametresFinance premiers = ParametresFinance.parDefaut(locataire);
        premiers.remplacer(FinanceFabrique.seuil("500"), modification(0, CHEF));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresFinance seconds = parametres().charger(locataire).orElseThrow();
        seconds.remplacer(SeuilApprobation.AUCUN, modification(1, CHEF));

        // Act
        parametres().enregistrer(seconds, new VersionAgregat(1));

        // Assert
        assertThat(parametres().charger(locataire)).get().satisfies(relus -> {
            assertThat(relus.seuil()).isEqualTo(SeuilApprobation.AUCUN);
            assertThat(relus.revision().version().numero()).isEqualTo(2);
            assertThat(relus.revision().auteur()).contains(CHEF);
        });
        assertThat(lectureParametres().parametres(locataire)).get().satisfies(vue -> {
            assertThat(vue.seuilApprobation()).isEmpty();
            assertThat(vue.version()).isEqualTo(2);
        });
        assertThat(parametres().charger(FinanceFabrique.locataire())).isEmpty();
        assertThat(lectureParametres().parametres(FinanceFabrique.locataire())).isEmpty();
    }

    @Test
    default void doitRefuserDesParametresEcritsSurUneVersionPerimee() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        ParametresFinance premiers = ParametresFinance.parDefaut(locataire);
        premiers.remplacer(FinanceFabrique.seuil("500"), modification(0, CHEF));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresFinance concurrents = ParametresFinance.parDefaut(locataire);
        concurrents.remplacer(FinanceFabrique.seuil("100"), modification(0, CONSEILLER));

        // Act
        Throwable refus = catchThrowable(() -> parametres().enregistrer(concurrents, VersionAgregat.INITIALE));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(lectureParametres().parametres(locataire)).get().satisfies(vue -> assertThat(vue.seuilApprobation())
                .hasValueSatisfying(seuil -> assertThat(seuil).isEqualByComparingTo("500")));
    }

    @Test
    default void doitRefuserLEcritureDUnTransfertInconnu() {
        // Arrange
        TransfertIntersite inconnu = FinanceFabrique.enTransit(FinanceFabrique.locataire(), FinanceFabrique.itineraire());

        // Act
        Throwable refus = catchThrowable(() -> transferts().enregistrer(inconnu, VersionAgregat.INITIALE, Optional.empty()));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(transferts().charger(inconnu.locataire(), new TransfertId(UUID.randomUUID()))).isEmpty();
    }
}
