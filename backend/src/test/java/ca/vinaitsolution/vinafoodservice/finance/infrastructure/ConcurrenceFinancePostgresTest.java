package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetDejaSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.LigneDejaDemandee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.NumeroFactureDejaSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.DemandeAjustementRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosDemandeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosTransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresBudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresFinanceRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EcritureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseDemandes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilDoubleControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.support.DeuxTransactions.simultanees;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Garanties du module finance sous concurrence (VF-73), jouées avant et après la réécriture en HQL : numéros de demande et de transfert
 * sans doublon, écritures sur la version lue (la seconde de deux écritures simultanées est refusée et nomme l'auteur de la première),
 * unicité tenue par la base (budget, numéro de facture, ligne de facture en cours, écriture d'un fait, imputation en échec d'un fait),
 * réservation de la file de reprise sans attente ni partage.
 */
class ConcurrenceFinancePostgresTest extends IntegrationPostgres {

    private static final int APPELS = 8;
    private static final int PAR_APPEL = 5;
    private static final long ATTENTE_MILLISECONDES = 500;
    private static final long DELAI_SECONDES = 60;
    private static final long SANS_ATTENTE_SECONDES = 5;
    private static final Acteur PREMIER = new Acteur("premiere-personne");
    private static final Acteur SECOND = new Acteur("seconde-personne");
    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private NumerosDemandeRepository numerosDemande;
    @Autowired
    private NumerosTransfertRepository numerosTransfert;
    @Autowired
    private BudgetRepository budgets;
    @Autowired
    private ParametresBudgetRepository parametresBudget;
    @Autowired
    private ParametresControleRepository parametresControle;
    @Autowired
    private ParametresFinanceRepository parametresFinance;
    @Autowired
    private FactureRepository factures;
    @Autowired
    private DemandeAjustementRepository demandes;
    @Autowired
    private TransfertRepository transferts;
    @Autowired
    private JournalRepository journal;
    @Autowired
    private ImputationsEnEchecRepository imputations;
    @Autowired
    private TransactionTemplate transaction;

    /** Les deux compteurs du module : demandes de crédit (par nature) et transferts. */
    enum Compteur {
        DEMANDES("SELECT dernier FROM finance.compteur_demande WHERE locataire_id = :locataire AND nature = 'CREDIT' AND annee = :annee"),
        TRANSFERTS("SELECT dernier FROM finance.compteur_transfert WHERE locataire_id = :locataire AND annee = :annee");

        private final String lecture;

        Compteur(String lecture) {
            this.lecture = lecture;
        }
    }

    /** Les trois réglages du tenant écrits sur la version lue. */
    enum Reglage {
        BUDGET, CONTROLE, FINANCE
    }

    @ParameterizedTest
    @EnumSource(Compteur.class)
    void doitNumeroterSansTrouNiDoublonMalgreDesAppelsSimultanes(Compteur compteur) {
        // Arrange
        CountDownLatch depart = new CountDownLatch(1);

        // Act
        List<Integer> obtenus = reserverEnParallele(compteur, depart);

        // Assert
        assertThat(obtenus).containsExactlyInAnyOrderElementsOf(IntStream.rangeClosed(1, APPELS * PAR_APPEL).boxed().toList());
    }

    @ParameterizedTest
    @EnumSource(Compteur.class)
    void doitDonnerLeDeuxiemeNumeroAuSecondDeDeuxPremiersNumerosSimultanesDeLAnnee(Compteur compteur) {
        // Act
        int second = simultanees(transaction, () -> prochain(compteur, 2027), () -> prochain(compteur, 2027)).join();

        // Assert
        assertThat(second).isEqualTo(2);
    }

    @ParameterizedTest
    @EnumSource(Compteur.class)
    void doitLaisserLeCompteurAuDeuxiemeRangApresDeuxPremiersNumerosSimultanes(Compteur compteur) {
        // Act
        simultanees(transaction, () -> prochain(compteur, 2027), () -> prochain(compteur, 2027)).join();

        // Assert
        assertThat(compteur(compteur, 2027)).isEqualTo(2);
    }

    @ParameterizedTest
    @EnumSource(Compteur.class)
    void doitRendreLePremierNumeroAuSecondQuandLaPremiereCreationEstAnnulee(Compteur compteur) {
        // Act
        int second = secondePendantUnePremiereAnnulee(compteur, 2030).join();

        // Assert
        assertThat(second).isEqualTo(1);
    }

    @ParameterizedTest
    @EnumSource(Compteur.class)
    void doitRendreLeRangDUneReservationAnnulee(Compteur compteur) {
        // Arrange
        prochain(compteur, 2029);

        // Act
        transaction.executeWithoutResult(statut -> {
            prochain(compteur, 2029);
            statut.setRollbackOnly();
        });

        // Assert
        assertThat(compteur(compteur, 2029)).isEqualTo(1);
    }

    @Test
    void doitRefuserLaSecondeDeDeuxEcrituresSimultaneesDUnBudgetEnNommantLAuteurDeLaPremiere() {
        // Arrange
        SiteId site = FinanceFabrique.site();
        budgets.ajouter(BudgetsFabrique.brouillon(locataire, site));
        Budget premier = budgets.charger(locataire, budgetDe(site)).orElseThrow();
        Budget second = budgets.charger(locataire, premier.id()).orElseThrow();
        premier.approuver(FinanceFabrique.modification(0, PREMIER));
        second.reviser(BudgetsFabrique.mensuel("12000"), FinanceFabrique.modification(0, SECOND));

        // Act
        CompletableFuture<Void> seconde = simultanees(transaction, () -> budgets.enregistrer(premier, VersionAgregat.INITIALE),
                () -> enregistrer(() -> budgets.enregistrer(second, VersionAgregat.INITIALE)));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains(PREMIER.sujet()));
    }

    @Test
    void doitRefuserLeSecondDeDeuxBudgetsSaisisEnMemeTempsPourLeMemeSiteExerciceEtPrestataire() {
        // Arrange
        SiteId site = FinanceFabrique.site();

        // Act
        CompletableFuture<Void> second = simultanees(transaction, () -> budgets.ajouter(BudgetsFabrique.brouillon(locataire, site)),
                () -> enregistrer(() -> budgets.ajouter(BudgetsFabrique.brouillon(locataire, site))));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(second::join).havingCause().isInstanceOf(BudgetDejaSaisi.class);
    }

    @ParameterizedTest
    @EnumSource(Reglage.class)
    void doitRefuserLaSecondeDeDeuxPremieresEcrituresSimultaneesDesReglagesEnNommantLAuteurDeLaPremiere(Reglage reglage) {
        // Act
        CompletableFuture<Void> seconde = simultanees(transaction, () -> regler(reglage, PREMIER),
                () -> enregistrer(() -> regler(reglage, SECOND)));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains(PREMIER.sujet()));
    }

    @ParameterizedTest
    @EnumSource(Reglage.class)
    void doitRefuserLaSecondeDeDeuxMisesAJourSimultaneesDesReglagesSurLaVersionLueEnNommantLAuteurDeLaPremiere(Reglage reglage) {
        // Arrange
        regler(reglage, new Acteur("auteur-initial"));

        // Act
        CompletableFuture<Void> seconde = simultanees(transaction, () -> regler(reglage, PREMIER, 1),
                () -> enregistrer(() -> regler(reglage, SECOND, 1)));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains(PREMIER.sujet()));
    }

    @Test
    void doitRefuserLaSecondeDeDeuxEmissionsSimultaneesDUneDemandeEnNommantLAuteurDeLaPremiere() {
        // Arrange
        FactureFournisseur facture = factureAjoutee("F-2026-0201");
        DemandeAjustement demande = ControlePrixFabrique.demande(locataire, facture, 1,
                List.of(ControlePrixFabrique.ajustement(facture.lignes().getFirst().denree(), "12.00")));
        demandes.ajouter(demande);
        DemandeAjustement copie = demandes.charger(locataire, demande.id()).orElseThrow();
        demande.emettre(ControlePrixFabrique.modification(0, PREMIER), SeuilDoubleControle.AUCUN);
        copie.emettre(ControlePrixFabrique.modification(0, SECOND), SeuilDoubleControle.AUCUN);

        // Act
        CompletableFuture<Void> seconde = simultanees(transaction, () -> demandes.enregistrer(demande, VersionAgregat.INITIALE),
                () -> enregistrer(() -> demandes.enregistrer(copie, VersionAgregat.INITIALE)));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains(PREMIER.sujet()));
    }

    @Test
    void doitRefuserLaSecondeDeDeuxDecisionsSimultaneesDUnTransfertEnNommantLAuteurDeLaPremiere() {
        // Arrange
        TransfertIntersite transfert = FinanceFabrique.transfert(locataire, FinanceFabrique.itineraire(), FinanceFabrique.seuil("1"),
                List.of(FinanceFabrique.ligne(1, "5", "1.80")));
        transferts.ajouter(transfert);
        TransfertIntersite copie = transferts.charger(locataire, transfert.id()).orElseThrow();
        transfert.refuser(new Motif("Budget du mois atteint"), FinanceFabrique.modification(0, PREMIER));
        copie.refuser(new Motif("Hors saison"), FinanceFabrique.modification(0, SECOND));

        // Act
        CompletableFuture<Void> seconde = simultanees(transaction,
                () -> transferts.enregistrer(transfert, VersionAgregat.INITIALE, Optional.empty()),
                () -> enregistrer(() -> transferts.enregistrer(copie, VersionAgregat.INITIALE, Optional.empty())));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains(PREMIER.sujet()));
    }

    @Test
    void doitRefuserLaSecondeDeDeuxSaisiesSimultaneesDuMemeNumeroDeFacture() {
        // Arrange
        ControlePrixFabrique.Destination destination = ControlePrixFabrique.Destination.nouvelle();

        // Act
        CompletableFuture<Void> seconde = simultanees(transaction, () -> factures.ajouter(facture("F-2026-0202", destination)),
                () -> enregistrer(() -> factures.ajouter(facture("F-2026-0202", destination))));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause().isInstanceOf(NumeroFactureDejaSaisi.class);
    }

    @Test
    void doitRefuserLaSecondeDeDeuxDemandesSimultaneesSurLaMemeLigneDeFacture() {
        // Arrange
        FactureFournisseur facture = factureAjoutee("F-2026-0203");
        DenreeId denree = facture.lignes().getFirst().denree();

        // Act
        CompletableFuture<Void> seconde = simultanees(transaction,
                () -> demandes.ajouter(ControlePrixFabrique.demande(locataire, facture, 1, List.of(ControlePrixFabrique.ajustement(denree,
                        "12.00")))),
                () -> enregistrer(() -> demandes.ajouter(ControlePrixFabrique.demande(locataire, facture, 2,
                        List.of(ControlePrixFabrique.ajustement(denree, "12.00"))))));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause().isInstanceOf(LigneDejaDemandee.class);
    }

    @Test
    void doitIgnorerUneEcritureRejoueeEnMemeTempsSansInterrompreLaTransactionDeLAppelant() {
        // Arrange
        Ecriture ecriture = BudgetsFabrique.ecriture(locataire, FinanceFabrique.site(), NatureEcriture.ENGAGEMENT, "264");
        Ecriture rejouee = new Ecriture(new EcritureId(UUID.randomUUID()), locataire, ecriture.imputation(), ecriture.mouvement(),
                ecriture.origine(), ecriture.inscrite());

        // Act
        boolean relue = simultanees(transaction, () -> journal.inscrire(locataire, List.of(ecriture)),
                () -> transaction.execute(statut -> {
                    journal.inscrire(locataire, List.of(rejouee));
                    return journal.contient(locataire, rejouee);
                })).join();

        // Assert
        assertThat(relue).isTrue();
    }

    @Test
    void doitNInscrireQuUneEcritureDUnFaitRejoueEnMemeTemps() {
        // Arrange
        Ecriture ecriture = BudgetsFabrique.ecriture(locataire, FinanceFabrique.site(), NatureEcriture.ENGAGEMENT, "264");
        Ecriture rejouee = new Ecriture(new EcritureId(UUID.randomUUID()), locataire, ecriture.imputation(), ecriture.mouvement(),
                ecriture.origine(), ecriture.inscrite());

        // Act
        simultanees(transaction, () -> journal.inscrire(locataire, List.of(ecriture)),
                () -> enregistrer(() -> journal.inscrire(locataire, List.of(rejouee)))).join();

        // Assert
        assertThat(nombre("SELECT count(*) FROM finance.ecriture WHERE locataire_id = :locataire")).isEqualTo(1);
    }

    @Test
    void doitIgnorerUnFaitConsigneDeuxFoisEnMemeTempsSansInterrompreLaTransactionDeLAppelant() {
        // Arrange
        FaitBudgetaire fait = ecritures(UUID.randomUUID());

        // Act
        boolean relue = simultanees(transaction, () -> imputations.consigner(consignee(fait)),
                () -> transaction.execute(statut -> {
                    ImputationEnEchec seconde = consignee(fait);
                    imputations.consigner(seconde);
                    return imputations.charger(locataire, seconde.id()).isEmpty();
                })).join();

        // Assert
        assertThat(relue).isTrue();
    }

    @Test
    void doitNeConsignerQuUneFoisUnFaitConsigneDeuxFoisEnMemeTemps() {
        // Arrange
        FaitBudgetaire fait = ecritures(UUID.randomUUID());

        // Act
        simultanees(transaction, () -> imputations.consigner(consignee(fait)), () -> enregistrer(() -> imputations.consigner(consignee(fait))))
                .join();

        // Assert
        assertThat(nombre("SELECT count(*) FROM finance.imputation_en_echec WHERE locataire_id = :locataire")).isEqualTo(1);
        assertThat(nombre("SELECT count(*) FROM finance.ligne_imputation_en_echec WHERE locataire_id = :locataire")).isEqualTo(2);
    }

    @Test
    void doitNeRemettreQuUneFoisEnAttenteUnFaitRepriConsigneDeuxFoisEnMemeTemps() {
        // Arrange
        FaitBudgetaire fait = ecritures(UUID.randomUUID());
        ImputationEnEchec reprise = consignee(fait);
        imputations.consigner(reprise);
        reprise.reussir(LE.plusSeconds(30));
        imputations.enregistrer(reprise);

        // Act
        simultanees(transaction, () -> imputations.consigner(consignee(fait, LE.plusSeconds(60), "premier-echec")),
                () -> enregistrer(() -> imputations.consigner(consignee(fait, LE.plusSeconds(90), "second-echec")))).join();

        // Assert
        assertThat(proprietaire().sql("SELECT etat || ' ' || dernier_code || ' ' || (reprise_le IS NULL) FROM finance.imputation_en_echec "
                + "WHERE locataire_id = :locataire").param("locataire", locataire.valeur()).query(String.class).list())
                .containsExactly("EN_ATTENTE premier-echec true");
    }

    @Test
    void doitGarderLesLignesDUnFaitRepriRemisEnAttenteParDeuxConsignationsSimultanees() {
        // Arrange
        FaitBudgetaire fait = ecritures(UUID.randomUUID());
        ImputationEnEchec reprise = consignee(fait);
        imputations.consigner(reprise);
        reprise.reussir(LE.plusSeconds(30));
        imputations.enregistrer(reprise);

        // Act
        simultanees(transaction, () -> imputations.consigner(consignee(fait, LE.plusSeconds(60), "premier-echec")),
                () -> enregistrer(() -> imputations.consigner(consignee(fait, LE.plusSeconds(90), "second-echec")))).join();

        // Assert
        assertThat(nombre("SELECT count(*) FROM finance.ligne_imputation_en_echec WHERE locataire_id = :locataire")).isEqualTo(2);
    }

    @Test
    void doitReserverSansAttendreLesEssaisDusQuUneAutreReservationNeTientPas() {
        // Arrange
        ImputationEnEchec premiere = consignee(ecritures(UUID.randomUUID()), LE);
        ImputationEnEchec seconde = consignee(ecritures(UUID.randomUUID()), LE.plusSeconds(10));
        imputations.consigner(premiere);
        imputations.consigner(seconde);
        Instant maintenant = LE.plus(Duration.ofMinutes(10));

        // Act
        List<List<ImputationEnEchec>> reservations = pendantLaPremiere(
                () -> imputations.reserverDues(locataire, maintenant, Duration.ofMinutes(5), 1),
                () -> imputations.reserverDues(locataire, maintenant, Duration.ofMinutes(5), 10));

        // Assert
        assertThat(reservations.get(1)).extracting(ImputationEnEchec::id).containsExactly(seconde.id());
    }

    /** {@value #APPELS} fils libérés ensemble réservent chacun {@value #PAR_APPEL} numéros, chacun dans sa transaction. */
    private List<Integer> reserverEnParallele(Compteur compteur, CountDownLatch depart) {
        Callable<List<Integer>> appel = () -> {
            depart.await();
            return IntStream.range(0, PAR_APPEL).mapToObj(rang -> prochain(compteur, 2026)).toList();
        };
        try (ExecutorService executeur = Executors.newFixedThreadPool(APPELS)) {
            List<Future<List<Integer>>> enCours = IntStream.range(0, APPELS).mapToObj(rang -> executeur.submit(appel)).toList();
            depart.countDown();
            return enCours.stream().flatMap(resultat -> lire(resultat).stream()).toList();
        }
    }

    private int prochain(Compteur compteur, int annee) {
        return switch (compteur) {
            case DEMANDES -> numerosDemande.prochain(locataire, NatureAjustement.CREDIT, annee);
            case TRANSFERTS -> numerosTransfert.prochain(locataire, annee);
        };
    }

    /** Dernier rang validé du compteur, lu par le propriétaire (hors de l'adaptateur, sans réserver de numéro). */
    private int compteur(Compteur compteur, int annee) {
        return proprietaire().sql(compteur.lecture).param("locataire", locataire.valeur()).param("annee", annee).query(Integer.class)
                .single();
    }

    private long nombre(String requete) {
        return proprietaire().sql(requete).param("locataire", locataire.valeur()).query(Long.class).single();
    }

    /** Première création de l'année tenue puis annulée pendant qu'une seconde attend ; rend l'issue de la seconde. */
    private CompletableFuture<Integer> secondePendantUnePremiereAnnulee(Compteur compteur, int annee) {
        return transaction.execute(statut -> {
            prochain(compteur, annee);
            CompletableFuture<Integer> seconde = CompletableFuture.supplyAsync(() -> prochain(compteur, annee));
            assertThatExceptionOfType(TimeoutException.class).isThrownBy(() -> seconde.get(ATTENTE_MILLISECONDES, TimeUnit.MILLISECONDS));
            statut.setRollbackOnly();
            return seconde;
        }).orTimeout(DELAI_SECONDES, TimeUnit.SECONDS);
    }

    private BudgetId budgetDe(SiteId site) {
        return new BudgetId(proprietaire()
                .sql("SELECT id FROM finance.budget WHERE locataire_id = :locataire AND site_id = :site")
                .param("locataire", locataire.valeur()).param("site", site.valeur()).query(UUID.class).single());
    }

    private void regler(Reglage reglage, Acteur par) {
        regler(reglage, par, 0);
    }

    /** Réglage écrit sur la version lue {@code version} (0 : première écriture), avec des valeurs propres à cette version. */
    private void regler(Reglage reglage, Acteur par, long version) {
        BigDecimal ecart = BigDecimal.valueOf(version);
        switch (reglage) {
            case BUDGET -> {
                ParametresBudget parametres = parametresBudget.charger(locataire).orElseGet(() -> ParametresBudget.parDefaut(locataire));
                parametres.remplacer(new SeuilsBudget(BigDecimal.valueOf(3).add(ecart), BigDecimal.valueOf(8).add(ecart)),
                        FinanceFabrique.modification(version, par));
                parametresBudget.enregistrer(parametres, new VersionAgregat(version));
            }
            case CONTROLE -> {
                ParametresControle parametres = parametresControle.charger(locataire).orElseGet(() -> ParametresControle.parDefaut(locataire));
                parametres.remplacer(new ParametresControle.Reglages(new ToleranceEcart(BigDecimal.ONE.add(ecart), BigDecimal.valueOf(5)),
                        SeuilDoubleControle.AUCUN, ReponseDemandes.LES_DEUX), ControlePrixFabrique.modification(version, par));
                parametresControle.enregistrer(parametres, new VersionAgregat(version));
            }
            case FINANCE -> {
                ParametresFinance parametres = parametresFinance.charger(locataire).orElseGet(() -> ParametresFinance.parDefaut(locataire));
                parametres.remplacer(FinanceFabrique.seuil(String.valueOf(500 + version)), FinanceFabrique.modification(version, par));
                parametresFinance.enregistrer(parametres, new VersionAgregat(version));
            }
        }
    }

    private FactureFournisseur facture(String numero, ControlePrixFabrique.Destination destination) {
        return ControlePrixFabrique.facture(locataire, ControlePrixFabrique.entete(numero, ControlePrixFabrique.JOUR, destination),
                List.of(ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "3", "92")));
    }

    private FactureFournisseur factureAjoutee(String numero) {
        FactureFournisseur facture = facture(numero, ControlePrixFabrique.Destination.nouvelle());
        factures.ajouter(facture);
        return facture;
    }

    private static FaitBudgetaire ecritures(UUID fait) {
        return new FaitBudgetaire.Ecritures(SourceEcriture.DEMANDE, fait, new FaitBudgetaire.Reference("CR-2026-0042",
                LocalDate.of(2026, 12, 14), "CAD"), List.of(new FaitBudgetaire.Ligne(UUID.randomUUID(), NatureEcriture.AJUSTEMENT,
                new BigDecimal("-12.50")), new FaitBudgetaire.Ligne(UUID.randomUUID(), NatureEcriture.AJUSTEMENT, new BigDecimal("3.00"))));
    }

    private ImputationEnEchec consignee(FaitBudgetaire fait) {
        return consignee(fait, LE);
    }

    private ImputationEnEchec consignee(FaitBudgetaire fait, Instant le) {
        return consignee(fait, le, "PessimisticLockException");
    }

    private ImputationEnEchec consignee(FaitBudgetaire fait, Instant le, String code) {
        return ImputationEnEchec.consigner(new ImputationEnEchecId(UUID.randomUUID()), locataire, fait, new ImputationEnEchec.Echec(code, le));
    }

    /** La seconde réservation s'exécute pendant que la première tient ses lignes ; elle doit répondre sans l'attendre. */
    private <T> List<T> pendantLaPremiere(Supplier<T> premiere, Supplier<T> seconde) {
        return transaction.execute(statut -> {
            T tenue = premiere.get();
            return List.of(tenue, lire(CompletableFuture.supplyAsync(seconde), SANS_ATTENTE_SECONDES));
        });
    }

    private static Void enregistrer(Runnable ecriture) {
        ecriture.run();
        return null;
    }

    private static <T> T lire(Future<T> resultat) {
        return lire(resultat, DELAI_SECONDES);
    }

    /** Résultat attendu au plus ce nombre de secondes : au-delà, l'appel a attendu un verrou et l'essai échoue. */
    private static <T> T lire(Future<T> resultat, long secondes) {
        try {
            return resultat.get(secondes, TimeUnit.SECONDS);
        } catch (Exception echec) {
            throw new IllegalStateException(echec);
        }
    }
}
