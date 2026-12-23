package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresEcritures;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetExerciceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CompteAPayerVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.EcritureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrevisionnelSaisiVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetDejaSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import java.math.BigDecimal;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresBudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PrevisionnelRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.RegularisationAchat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EcritureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrevisionnelSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SoldeFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique.APPROBATEUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique.AUTEUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique.EXERCICE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.modification;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Contrat des ports des budgets (VF-22), exécuté contre la doublure et contre PostgreSQL (LSP ; ADR 0159, 0160). */
public interface RegistresBudgetsContrat {

    Pagination PREMIERE_PAGE = new Pagination(1, 20);

    BudgetRepository budgets();

    JournalRepository journal();

    ParametresBudgetRepository parametres();

    PrevisionnelRepository previsionnels();

    BudgetsLecture lectureBudgets();

    EcrituresLecture lectureEcritures();

    FactureRepository factures();

    @Test
    default void doitRelireUnBudgetSaisiDansSonSeulTenant() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        Budget budget = BudgetsFabrique.brouillon(locataire, FinanceFabrique.site());

        // Act
        budgets().ajouter(budget);

        // Assert
        assertThat(budgets().charger(locataire, budget.id())).get().satisfies(relu -> {
            assertThat(relu.affectation()).isEqualTo(budget.affectation());
            assertThat(relu.revisions()).isEqualTo(budget.revisions());
            assertThat(relu.revision().version()).isEqualTo(budget.revision().version());
        });
        assertThat(budgets().charger(FinanceFabrique.locataire(), budget.id())).isEmpty();
        assertThat(lectureBudgets().budget(FinanceFabrique.locataire(), budget.id())).isEmpty();
    }

    @Test
    default void doitRefuserUnSecondBudgetPourLeMemeSiteExerciceEtPrestataire() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        SiteId site = FinanceFabrique.site();
        budgets().ajouter(BudgetsFabrique.brouillon(locataire, site));
        Budget doublon = BudgetsFabrique.brouillon(locataire, site);

        // Act & Assert
        assertThatExceptionOfType(BudgetDejaSaisi.class).isThrownBy(() -> budgets().ajouter(doublon));
    }

    @Test
    default void doitEnregistrerLApprobationPuisUneNouvelleRevision() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        Budget budget = BudgetsFabrique.brouillon(locataire, FinanceFabrique.site());
        budgets().ajouter(budget);
        Budget approuve = budgets().charger(locataire, budget.id()).orElseThrow();
        approuve.approuver(modification(0, APPROBATEUR));
        budgets().enregistrer(approuve, VersionAgregat.INITIALE);
        Budget revise = budgets().charger(locataire, budget.id()).orElseThrow();
        revise.reviser(BudgetsFabrique.mensuel("12000"), modification(1, AUTEUR));

        // Act
        budgets().enregistrer(revise, approuve.revision().version());

        // Assert
        Optional<BudgetDetailVue> detail = lectureBudgets().budget(locataire, budget.id());
        assertThat(detail).get().satisfies(vue -> {
            assertThat(vue.budget().etat()).isEqualTo(EtatBudget.BROUILLON.name());
            assertThat(vue.budget().revisions()).isEqualTo(new BudgetVue.Revisions(2, Optional.of(1)));
            assertThat(vue.budget().version()).isEqualTo(2);
            assertThat(vue.budget().montantAnnuel()).isEqualByComparingTo("144000");
            assertThat(vue.montantsApprouves()).get().asList().hasSize(12);
            assertThat(vue.revisions()).extracting(BudgetDetailVue.RevisionBudgetVue::numero).containsExactly(2, 1);
            assertThat(vue.revisions().get(1).approuveePar()).contains(APPROBATEUR.sujet());
        });
    }

    @Test
    default void doitRefuserDEnregistrerUnBudgetSurUneVersionDepassee() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        Budget budget = BudgetsFabrique.brouillon(locataire, FinanceFabrique.site());
        budgets().ajouter(budget);
        Budget premier = budgets().charger(locataire, budget.id()).orElseThrow();
        Budget second = budgets().charger(locataire, budget.id()).orElseThrow();
        premier.approuver(modification(0, APPROBATEUR));
        budgets().enregistrer(premier, budget.revision().version());
        second.reviser(BudgetsFabrique.mensuel("1"), modification(0, AUTEUR));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> budgets().enregistrer(second,
                budget.revision().version()));
    }

    @Test
    default void doitListerLesBudgetsSelonLExerciceLEtatLeSiteEtLaPortee() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        SiteId camp = FinanceFabrique.site();
        SiteId cafeteria = FinanceFabrique.site();
        Budget approuve = BudgetsFabrique.brouillon(locataire, camp);
        budgets().ajouter(approuve);
        Budget relu = budgets().charger(locataire, approuve.id()).orElseThrow();
        relu.approuver(modification(0, APPROBATEUR));
        budgets().enregistrer(relu, approuve.revision().version());
        Budget brouillon = BudgetsFabrique.brouillon(locataire, cafeteria);
        budgets().ajouter(brouillon);
        CriteresBudgets approuves = CriteresBudgets.pourControleInterne(Optional.of(EXERCICE), Optional.empty(), Optional.of(EtatBudget.APPROUVE),
                Optional.empty());

        // Act
        Page<BudgetVue> page = lectureBudgets().budgets(locataire, approuves, PREMIERE_PAGE);

        // Assert
        assertThat(page.total()).isEqualTo(1);
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.id()).isEqualTo(approuve.id().valeur());
            assertThat(vue.lieu().siteId()).isEqualTo(camp.valeur());
            assertThat(vue.lieu().prestataireNom()).isEqualTo("Cuisine boréale");
            assertThat(vue.etat()).isEqualTo("APPROUVE");
            assertThat(vue.revisions()).isEqualTo(new BudgetVue.Revisions(1, Optional.of(1)));
            assertThat(vue.devise()).isEqualTo("CAD");
            assertThat(vue.exercice()).isEqualTo(2026);
        });
        assertThat(lectureBudgets().budgets(locataire, CriteresBudgets.pourControleInterne(Optional.empty(), Optional.of(cafeteria),
                Optional.of(EtatBudget.BROUILLON), Optional.empty()), PREMIERE_PAGE).elements()).extracting(BudgetVue::id)
                .containsExactly(brouillon.id().valeur());
        assertThat(lectureBudgets().budgets(locataire, CriteresBudgets.pourControleInterne(Optional.of(new Exercice(2027)), Optional.empty(),
                Optional.empty(), Optional.empty()), PREMIERE_PAGE).total()).isZero();
        assertThat(lectureBudgets().budgets(locataire, CriteresBudgets.pourControleInterne(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.of(Set.of(cafeteria))), PREMIERE_PAGE).elements()).extracting(BudgetVue::id)
                .containsExactly(brouillon.id().valeur());
        assertThat(lectureBudgets().budgets(locataire, CriteresBudgets.pourControleInterne(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.of(Set.of())), PREMIERE_PAGE).total()).isZero();
        assertThat(lectureBudgets().budgets(locataire, CriteresBudgets.pourControleInterne(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty()), new Pagination(2, 1)).elements()).hasSize(1);
    }

    @Test
    default void doitTenirUnBudgetParPrestataireSurSaPeriodeDeService() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        SiteId relais = FinanceFabrique.site();
        PeriodeService premier = new PeriodeService(EXERCICE.du(), LocalDate.of(2026, 6, 30));
        PeriodeService second = new PeriodeService(LocalDate.of(2026, 7, 1), EXERCICE.au());
        Budget entrant = BudgetsFabrique.approuve(locataire, new Budget.Affectation(relais, new Budget.Prestataire(
                new PrestataireId(UUID.randomUUID()), "Cuisine boréale"), EXERCICE, Devise.CAD, second), BudgetsFabrique.semestres("0", "6000"));
        Budget sortant = BudgetsFabrique.approuve(locataire, new Budget.Affectation(relais, new Budget.Prestataire(
                new PrestataireId(UUID.randomUUID()), "Saveurs du Nord"), EXERCICE, Devise.CAD, premier), BudgetsFabrique.semestres("3000", "0"));
        budgets().ajouter(entrant);

        // Act
        budgets().ajouter(sortant);

        // Assert
        assertThat(budgets().charger(locataire, sortant.id())).hasValueSatisfying(relu ->
                assertThat(relu.affectation().periode()).isEqualTo(premier));
        assertThat(lectureBudgets().budgets(locataire, CriteresBudgets.pourControleInterne(Optional.of(EXERCICE), Optional.of(relais), Optional.empty(),
                Optional.empty()), PREMIERE_PAGE).elements()).extracting(vue -> vue.lieu().prestataireNom(), vue -> vue.lieu().periode())
                .containsExactly(tuple("Saveurs du Nord", premier), tuple("Cuisine boréale", second));
        assertThat(lectureBudgets().budgetsExercice(locataire, EXERCICE)).extracting(BudgetExerciceVue::budgetId, BudgetExerciceVue::periode)
                .containsExactly(tuple(sortant.id().valeur(), premier), tuple(entrant.id().valeur(), second));
        assertThat(lectureBudgets().budget(locataire, entrant.id())).hasValueSatisfying(detail ->
                assertThat(detail.budget().lieu().periode()).isEqualTo(second));
    }

    @Test
    default void doitDonnerLesMontantsApprouvesDesBudgetsDeLExercice() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        SiteId camp = FinanceFabrique.site();
        Budget approuve = BudgetsFabrique.brouillon(locataire, camp);
        budgets().ajouter(approuve);
        Budget relu = budgets().charger(locataire, approuve.id()).orElseThrow();
        relu.approuver(modification(0, APPROBATEUR));
        budgets().enregistrer(relu, approuve.revision().version());
        SiteId cafeteria = FinanceFabrique.site();
        budgets().ajouter(BudgetsFabrique.brouillon(locataire, cafeteria));

        // Act
        List<BudgetExerciceVue> exercice = lectureBudgets().budgetsExercice(locataire, EXERCICE);

        // Assert
        assertThat(exercice).hasSize(2);
        assertThat(exercice).filteredOn(vue -> vue.siteId().equals(camp.valeur())).singleElement().satisfies(vue -> {
            assertThat(vue.etat()).isEqualTo(EtatBudget.APPROUVE);
            assertThat(vue.approuve()).contains(BudgetsFabrique.mensuel("10000"));
            assertThat(vue.prestataire().nom()).isEqualTo("Cuisine boréale");
            assertThat(vue.budgetId()).isEqualTo(approuve.id().valeur());
        });
        assertThat(exercice).filteredOn(vue -> vue.siteId().equals(cafeteria.valeur())).singleElement().satisfies(vue -> {
            assertThat(vue.etat()).isEqualTo(EtatBudget.BROUILLON);
            assertThat(vue.approuve()).isEmpty();
        });
        assertThat(lectureBudgets().budgetsExercice(locataire, new Exercice(2027))).isEmpty();
    }

    @Test
    default void doitEnregistrerLesSeuilsSurLaVersionLue() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        ParametresBudget parametres = ParametresBudget.parDefaut(locataire);
        parametres.remplacer(new SeuilsBudget(q("3"), q("8")), modification(0, AUTEUR));

        // Act
        parametres().enregistrer(parametres, VersionAgregat.INITIALE);

        // Assert
        assertThat(lectureBudgets().parametres(locataire)).get().satisfies(vue -> {
            assertThat(vue.seuils()).isEqualTo(new SeuilsBudget(q("3"), q("8")));
            assertThat(vue.version()).isEqualTo(1);
        });
        assertThat(parametres().charger(FinanceFabrique.locataire())).isEmpty();
        ParametresBudget suivants = parametres().charger(locataire).orElseThrow();
        suivants.remplacer(new SeuilsBudget(q("4"), q("9")), modification(1, AUTEUR));
        parametres().enregistrer(suivants, parametres.revision().version());
        assertThat(parametres().charger(locataire)).map(ParametresBudget::seuils).contains(new SeuilsBudget(q("4"), q("9")));
    }

    @Test
    default void doitRefuserDesSeuilsSurUneVersionDepassee() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        ParametresBudget premiers = ParametresBudget.parDefaut(locataire);
        premiers.remplacer(new SeuilsBudget(q("3"), q("8")), modification(0, AUTEUR));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresBudget concurrents = ParametresBudget.parDefaut(locataire);
        concurrents.remplacer(new SeuilsBudget(q("6"), q("9")), modification(0, AUTEUR));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> parametres().enregistrer(concurrents,
                VersionAgregat.INITIALE));
    }

    @Test
    default void doitInscrireLeJournalDUnAchatUneSeuleFoisParFaitNatureEtSite() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        SiteId site = FinanceFabrique.site();
        UUID commande = UUID.randomUUID();
        Ecriture engagement = BudgetsFabrique.achat(locataire, site, new BudgetsFabrique.Achat(SourceEcriture.COMMANDE,
                NatureEcriture.ENGAGEMENT, "264", commande, Optional.empty()));
        Ecriture levee = BudgetsFabrique.achat(locataire, site, new BudgetsFabrique.Achat(SourceEcriture.RECEPTION,
                NatureEcriture.ENGAGEMENT, "-264", commande, Optional.empty()));
        Ecriture constat = BudgetsFabrique.achat(locataire, site, new BudgetsFabrique.Achat(SourceEcriture.RECEPTION,
                NatureEcriture.COMPTE_A_PAYER, "264", commande, Optional.empty()));
        journal().verrouillerAchat(locataire, new CommandeId(commande));
        journal().inscrire(locataire, List.of(engagement, levee, constat));

        // Act
        journal().inscrire(locataire, List.of(new Ecriture(new EcritureId(UUID.randomUUID()), locataire, engagement.imputation(), engagement.mouvement(), engagement.origine(), engagement.inscrite())));

        // Assert
        RegularisationAchat.Inscrit inscrit = journal().inscritAchat(locataire, new CommandeId(commande));
        assertThat(inscrit.engage()).isEqualByComparingTo("0");
        assertThat(inscrit.aPayer()).isEqualByComparingTo("264");
        RegularisationAchat.Inscrit ailleurs = journal().inscritAchat(FinanceFabrique.locataire(), new CommandeId(commande));
        assertThat(ailleurs.engage().add(ailleurs.aPayer())).isEqualByComparingTo("0");
        assertThat(lectureEcritures().ecritures(locataire, BudgetsFabrique.ecrituresDuSiteEntier(EXERCICE, Optional.empty(), Optional.empty(),
                Optional.empty()), PREMIERE_PAGE).total()).isEqualTo(3);
    }

    @Test
    default void doitReconnaitreUneEcritureDejaInscritePourLeMemeFait() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        SiteId site = FinanceFabrique.site();
        UUID commande = UUID.randomUUID();
        Ecriture engagement = BudgetsFabrique.achat(locataire, site, new BudgetsFabrique.Achat(SourceEcriture.COMMANDE,
                NatureEcriture.ENGAGEMENT, "264", commande, Optional.empty()));
        journal().inscrire(locataire, List.of(engagement));
        Ecriture autreSite = BudgetsFabrique.achat(locataire, FinanceFabrique.site(), new BudgetsFabrique.Achat(SourceEcriture.COMMANDE,
                NatureEcriture.ENGAGEMENT, "264", commande, Optional.empty()));

        // Act
        List<Boolean> inscrites = List.of(journal().contient(locataire, engagement), journal().contient(locataire, autreSite),
                journal().contient(FinanceFabrique.locataire(), engagement));

        // Assert
        assertThat(inscrites).containsExactly(true, false, false);
    }

    @Test
    default void doitLireLeMontantFactureEtLeSoldeAPayerDUneCommande() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        FactureFournisseur facture = facture(locataire, "F-2026-0101");
        factures().ajouter(facture);
        UUID commande = facture.entete().commande().id();
        journal().verrouillerFacture(locataire, facture.id());
        journal().inscrire(locataire, List.of(BudgetsFabrique.achat(locataire, facture.entete().site(), new BudgetsFabrique.Achat(
                SourceEcriture.DEBOURS, NatureEcriture.DEBOURS, "100", commande, Optional.of(facture.id())))));

        // Act
        Optional<SoldeFacture> solde = journal().solde(locataire, facture.id());

        // Assert
        assertThat(solde).get().satisfies(trouve -> {
            assertThat(trouve.numero()).isEqualTo("F-2026-0101");
            assertThat(trouve.site()).isEqualTo(facture.entete().site());
            assertThat(trouve.devise().code()).isEqualTo("CAD");
            assertThat(trouve.montant()).isEqualByComparingTo("276");
            assertThat(trouve.solde()).isEqualByComparingTo("176");
        });
        assertThat(journal().factureAchat(locataire, new CommandeId(commande))).hasValueSatisfying(montant ->
                assertThat(montant).isEqualByComparingTo("276"));
        assertThat(journal().factureAchat(locataire, new CommandeId(UUID.randomUUID()))).isEmpty();
        assertThat(journal().solde(FinanceFabrique.locataire(), facture.id())).isEmpty();
    }

    @Test
    default void doitListerLesComptesAPayerDeLExerciceAvecLeurDebourse() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        FactureFournisseur facture = facture(locataire, "F-2026-0102");
        factures().ajouter(facture);
        journal().inscrire(locataire, List.of(BudgetsFabrique.achat(locataire, facture.entete().site(), new BudgetsFabrique.Achat(
                SourceEcriture.DEBOURS, NatureEcriture.DEBOURS, "76", facture.entete().commande().id(), Optional.of(facture.id())))));
        SiteId site = facture.entete().site();

        // Act
        Page<CompteAPayerVue> comptes = lectureEcritures().comptesAPayer(locataire, BudgetsFabrique.ecrituresDuSiteEntier(EXERCICE, Optional.of(site),
                Optional.empty(), Optional.of(Set.of(site))), PREMIERE_PAGE);

        // Assert
        assertThat(comptes.total()).isEqualTo(1);
        assertThat(comptes.elements()).singleElement().satisfies(compte -> {
            assertThat(compte.factureId()).isEqualTo(facture.id().valeur());
            assertThat(compte.piece()).isEqualTo(new CompteAPayerVue.Piece("F-2026-0102", ControlePrixFabrique.JOUR,
                    facture.entete().fournisseurNom()));
            assertThat(compte.lieu().siteId()).isEqualTo(site.valeur());
            assertThat(compte.montant()).isEqualByComparingTo("276");
            assertThat(compte.debourse()).isEqualByComparingTo("76");
            assertThat(compte.solde()).isEqualByComparingTo("200");
            assertThat(compte.devise()).isEqualTo("CAD");
        });
        assertThat(lectureEcritures().comptesAPayer(locataire, BudgetsFabrique.ecrituresDuSiteEntier(new Exercice(2025), Optional.empty(),
                Optional.empty(), Optional.empty()), PREMIERE_PAGE).total()).isZero();
        assertThat(lectureEcritures().comptesAPayer(locataire, BudgetsFabrique.ecrituresDuSiteEntier(EXERCICE, Optional.empty(), Optional.empty(),
                Optional.of(Set.of())), PREMIERE_PAGE).total()).isZero();
    }

    @Test
    default void doitCumulerLesEcrituresParSiteEtParJourDansLaFenetre() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        SiteId camp = FinanceFabrique.site();
        SiteId autre = FinanceFabrique.site();
        LocalDate lundi = LocalDate.of(2026, 3, 2);
        journal().inscrire(locataire, List.of(
                BudgetsFabrique.ecriture(locataire, new Ecriture.Imputation(camp, lundi), NatureEcriture.COMPTE_A_PAYER, "100"),
                BudgetsFabrique.ecriture(locataire, new Ecriture.Imputation(camp, lundi), NatureEcriture.COMPTE_A_PAYER, "50"),
                BudgetsFabrique.ecriture(locataire, new Ecriture.Imputation(camp, lundi.plusDays(1)), NatureEcriture.ENGAGEMENT, "30"),
                BudgetsFabrique.ecriture(locataire, new Ecriture.Imputation(camp, lundi.plusDays(40)), NatureEcriture.ENGAGEMENT, "999"),
                BudgetsFabrique.ecriture(locataire, new Ecriture.Imputation(autre, lundi), NatureEcriture.COMPTE_A_PAYER, "7")));
        CriteresFenetre fenetre = new CriteresFenetre(lundi, lundi.plusDays(6), Set.of(camp));

        // Act
        List<CumulSiteVue> parSite = lectureEcritures().cumulsParSite(locataire, fenetre);

        // Assert
        assertThat(parSite).extracting(CumulSiteVue::siteId, CumulSiteVue::nature, cumul -> cumul.somme().setScale(2))
                .containsExactlyInAnyOrder(tuple(camp.valeur(), NatureEcriture.COMPTE_A_PAYER,
                        q("150.00")), tuple(camp.valeur(), NatureEcriture.ENGAGEMENT, q("30.00")));
        assertThat(lectureEcritures().cumulsParJour(locataire, fenetre)).extracting(CumulJourVue::jour, CumulJourVue::nature,
                cumul -> cumul.somme().setScale(2)).containsExactlyInAnyOrder(
                tuple(lundi, NatureEcriture.COMPTE_A_PAYER, q("150.00")),
                tuple(lundi.plusDays(1), NatureEcriture.ENGAGEMENT, q("30.00")));
        assertThat(lectureEcritures().cumulsParSiteEtJour(locataire, new CriteresFenetre(lundi, lundi.plusDays(6), Set.of(camp, autre))))
                .extracting(CumulSiteJourVue::siteId, CumulSiteJourVue::jour, CumulSiteJourVue::nature, cumul -> cumul.somme().setScale(2))
                .containsExactlyInAnyOrder(tuple(camp.valeur(), lundi, NatureEcriture.COMPTE_A_PAYER, q("150.00")),
                        tuple(camp.valeur(), lundi.plusDays(1), NatureEcriture.ENGAGEMENT, q("30.00")),
                        tuple(autre.valeur(), lundi, NatureEcriture.COMPTE_A_PAYER, q("7.00")));
        assertThat(lectureEcritures().cumulsParSite(locataire, new CriteresFenetre(lundi, lundi, Set.of()))).isEmpty();
        assertThat(lectureEcritures().derniereEcriture(locataire)).contains(lundi.plusDays(40));
        assertThat(lectureEcritures().derniereEcriture(FinanceFabrique.locataire())).isEmpty();
    }

    @Test
    default void doitListerLesEcrituresRecentesDAbordSelonLaNatureEtLeSite() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        SiteId camp = FinanceFabrique.site();
        Ecriture ancienne = BudgetsFabrique.ecriture(locataire, new Ecriture.Imputation(camp, LocalDate.of(2026, 3, 2)),
                NatureEcriture.CHARGE_INTERNE, "9");
        Ecriture recente = BudgetsFabrique.ecriture(locataire, new Ecriture.Imputation(camp, LocalDate.of(2026, 3, 9)),
                NatureEcriture.CHARGE_INTERNE, "-9");
        journal().inscrire(locataire, List.of(ancienne, recente, BudgetsFabrique.ecriture(locataire, new Ecriture.Imputation(camp,
                LocalDate.of(2026, 3, 5)), NatureEcriture.ENGAGEMENT, "1")));

        // Act
        Page<EcritureVue> page = lectureEcritures().ecritures(locataire, BudgetsFabrique.ecrituresDuSiteEntier(EXERCICE, Optional.of(camp),
                Optional.of(NatureEcriture.CHARGE_INTERNE), Optional.of(Set.of(camp))), PREMIERE_PAGE);

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(EcritureVue::id).containsExactly(recente.id().valeur(), ancienne.id().valeur());
        assertThat(page.elements().getFirst()).satisfies(vue -> {
            assertThat(vue.lieu().siteId()).isEqualTo(camp.valeur());
            assertThat(vue.date()).isEqualTo(LocalDate.of(2026, 3, 9));
            assertThat(vue.montant().nature()).isEqualTo("CHARGE_INTERNE");
            assertThat(vue.montant().valeur()).isEqualByComparingTo("-9");
            assertThat(vue.montant().devise()).isEqualTo("CAD");
            assertThat(vue.origine()).isEqualTo(new EcritureVue.Origine("COMMANDE", "C-2026-0001"));
            assertThat(vue.inscriteLe()).isEqualTo(FinanceFabrique.LE);
        });
        assertThat(lectureEcritures().ecritures(locataire, BudgetsFabrique.ecrituresDuSiteEntier(new Exercice(2025), Optional.empty(), Optional.empty(),
                Optional.empty()), PREMIERE_PAGE).total()).isZero();
    }

    @Test
    default void doitRetenirLeDernierPrevisionnelSaisiParSiteEtSemaine() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        SiteId site = FinanceFabrique.site();
        SemaineIso semaine = SemaineIso.lire("2026-W49");
        Acteur gerant = FinanceFabrique.GERANT;
        previsionnels().inscrire(locataire, new PrevisionnelSaisi(site, semaine, q("60000"), new Acte(gerant, FinanceFabrique.LE),
                Optional.empty()));
        previsionnels().inscrire(locataire, new PrevisionnelSaisi(site, semaine, q("64000"), new Acte(gerant,
                FinanceFabrique.LE.plusSeconds(60)), Optional.empty()));
        previsionnels().inscrire(locataire, new PrevisionnelSaisi(site, SemaineIso.lire("2026-W40"), q("1"), new Acte(gerant,
                Instant.parse("2026-10-01T12:00:00Z")), Optional.empty()));

        // Act
        List<PrevisionnelSaisiVue> saisis = lectureEcritures().previsionnels(locataire, new CriteresFenetre(semaine.du().minusWeeks(5),
                semaine.au(), Set.of(site)), new PartBudget.SiteEntier());

        // Assert
        assertThat(saisis).singleElement().satisfies(saisi -> {
            assertThat(saisi.siteId()).isEqualTo(site.valeur());
            assertThat(saisi.semaine()).isEqualTo(semaine);
            assertThat(saisi.montant()).isEqualByComparingTo("64000");
            assertThat(saisi.prestataire()).isEmpty();
            assertThat(saisi.saisiLe()).isEqualTo(FinanceFabrique.LE.plusSeconds(60));
        });
        assertThat(lectureEcritures().previsionnels(FinanceFabrique.locataire(), new CriteresFenetre(semaine.du(), semaine.au(),
                Set.of(site)), new PartBudget.SiteEntier())).isEmpty();
    }

    @Test
    default void doitNeRendreAChaquePrestataireQueSaDerniereSaisieEtAuSiteEntierLaDerniereDeChaqueAuteur() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        SiteId site = FinanceFabrique.site();
        SemaineIso transition = SemaineIso.lire("2026-W27");
        UUID sortant = UUID.randomUUID();
        UUID entrant = UUID.randomUUID();
        previsionnels().inscrire(locataire, new PrevisionnelSaisi(site, transition, q("900"), new Acte(FinanceFabrique.GERANT,
                FinanceFabrique.LE), Optional.of(new PrestataireId(sortant))));
        previsionnels().inscrire(locataire, new PrevisionnelSaisi(site, transition, q("400"), new Acte(FinanceFabrique.GERANT,
                FinanceFabrique.LE.plusSeconds(60)), Optional.of(new PrestataireId(entrant))));
        previsionnels().inscrire(locataire, new PrevisionnelSaisi(site, SemaineIso.lire("2026-W26"), q("7"), new Acte(FinanceFabrique.GERANT,
                FinanceFabrique.LE), Optional.empty()));
        CriteresFenetre fenetre = new CriteresFenetre(LocalDate.of(2026, 6, 22), transition.au(), Set.of(site));

        // Act
        List<List<PrevisionnelSaisiVue>> lus = Stream.of(new PartBudget.DuPrestataire(sortant), new PartBudget.DuPrestataire(entrant),
                new PartBudget.SiteEntier(), new PartBudget.Aucune()).map(part -> lectureEcritures().previsionnels(locataire, fenetre, part)).toList();

        // Assert
        assertThat(lus.get(0)).extracting(PrevisionnelSaisiVue::montant).containsExactly(q("900.00"));
        assertThat(lus.get(1)).extracting(PrevisionnelSaisiVue::montant).containsExactly(q("400.00"));
        assertThat(lus.get(2)).extracting(saisi -> saisi.semaine().toString(), PrevisionnelSaisiVue::montant, PrevisionnelSaisiVue::prestataire)
                .containsExactlyInAnyOrder(tuple("2026-W26", q("7.00"), Optional.empty()), tuple("2026-W27", q("900.00"), Optional.of(sortant)),
                        tuple("2026-W27", q("400.00"), Optional.of(entrant)));
        assertThat(lus.get(3)).isEmpty();
    }

    @Test
    default void doitLireUneFactureEtrangereDansLaDeviseDeTenueEtPublierSaConversion() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        ControlePrixFabrique.Destination destination = ControlePrixFabrique.Destination.nouvelle();
        FactureFournisseur.Entete entete = new FactureFournisseur.Entete(new FactureFournisseur.Emission(new NumeroFacture("F-US-0001"),
                ControlePrixFabrique.JOUR), destination.fournisseur(), "Importateur (fictif)", destination.site(),
                new CommandeRattachee(UUID.randomUUID(), "C-2026-0010"), new Devise("USD"));
        TauxApplique taux = new TauxApplique(new Devise("USD"), Devise.CAD, ControlePrixFabrique.JOUR.minusDays(3), new BigDecimal("1.5"));
        FactureFournisseur facture = ControlePrixFabrique.facture(locataire, entete, List.of(
                ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "1", "0.01"),
                ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "3", "92")), taux);
        factures().ajouter(facture);
        UUID commande = entete.commande().id();
        journal().inscrire(locataire, List.of(BudgetsFabrique.achat(locataire, destination.site(), new BudgetsFabrique.Achat(
                SourceEcriture.FACTURE, NatureEcriture.COMPTE_A_PAYER, "414.02", commande, Optional.of(facture.id())))));

        // Act
        Page<CompteAPayerVue> comptes = lectureEcritures().comptesAPayer(locataire, BudgetsFabrique.ecrituresDuSiteEntier(EXERCICE, Optional.empty(),
                Optional.empty(), Optional.empty()), PREMIERE_PAGE);

        // Assert
        // 0,01 × 1,5 → 0,02 et 276,00 × 1,5 = 414,00, soit 414,02 dans la devise de tenue
        assertThat(journal().factureAchat(locataire, new CommandeId(commande))).hasValueSatisfying(montant ->
                assertThat(montant).isEqualByComparingTo("414.02"));
        assertThat(journal().solde(locataire, facture.id())).get().satisfies(solde -> {
            assertThat(solde.devise()).isEqualTo(Devise.CAD);
            assertThat(solde.montant()).isEqualByComparingTo("414.02");
        });
        assertThat(comptes.elements()).singleElement().satisfies(compte -> {
            assertThat(compte.montant()).isEqualByComparingTo("414.02");
            assertThat(compte.devise()).isEqualTo("CAD");
            assertThat(compte.conversion()).get().satisfies(conversion -> {
                assertThat(conversion.devise()).isEqualTo("USD");
                assertThat(conversion.montant()).isEqualByComparingTo("276.01");
                assertThat(conversion.taux()).isEqualByComparingTo("1.5");
                assertThat(conversion.dateEffet()).isEqualTo(ControlePrixFabrique.JOUR.minusDays(3));
            });
        });
        assertThat(lectureEcritures().ecritures(locataire, BudgetsFabrique.ecrituresDuSiteEntier(EXERCICE, Optional.empty(), Optional.empty(),
                Optional.empty()), PREMIERE_PAGE).elements()).singleElement().satisfies(ecriture ->
                assertThat(ecriture.conversion()).get().satisfies(conversion -> {
                    assertThat(conversion.devise()).isEqualTo("USD");
                    assertThat(conversion.taux()).isEqualByComparingTo("1.5");
                }));
    }

    @Test
    default void doitNePublierAucuneConversionPourUneFactureDansLaDeviseDeTenue() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        FactureFournisseur facture = facture(locataire, "F-2026-0103");
        factures().ajouter(facture);
        journal().inscrire(locataire, List.of(BudgetsFabrique.achat(locataire, facture.entete().site(), new BudgetsFabrique.Achat(
                SourceEcriture.FACTURE, NatureEcriture.COMPTE_A_PAYER, "276", facture.entete().commande().id(), Optional.of(facture.id())))));

        // Act
        Page<CompteAPayerVue> comptes = lectureEcritures().comptesAPayer(locataire, BudgetsFabrique.ecrituresDuSiteEntier(EXERCICE, Optional.empty(),
                Optional.empty(), Optional.empty()), PREMIERE_PAGE);

        // Assert
        assertThat(comptes.elements()).singleElement().satisfies(compte -> assertThat(compte.conversion()).isEmpty());
        assertThat(lectureEcritures().ecritures(locataire, BudgetsFabrique.ecrituresDuSiteEntier(EXERCICE, Optional.empty(), Optional.empty(),
                Optional.empty()), PREMIERE_PAGE).elements()).singleElement()
                .satisfies(ecriture -> assertThat(ecriture.conversion()).isEmpty());
    }

    /** Budget approuvé de ce prestataire sur le site, borné à la période (ADR 0173). */
    private static Budget budgetDe(LocataireId locataire, SiteId site, UUID prestataire, PeriodeService periode) {
        return BudgetsFabrique.approuve(locataire, new Budget.Affectation(site, new Budget.Prestataire(new PrestataireId(prestataire),
                "Prestataire " + prestataire), EXERCICE, Devise.CAD, periode), BudgetsFabrique.mensuel("0"));
    }

    @Test
    default void doitNeListerQueLesBudgetsDuPrestataireDemande() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        SiteId relais = FinanceFabrique.site();
        UUID entrant = UUID.randomUUID();
        budgets().ajouter(budgetDe(locataire, relais, UUID.randomUUID(), new PeriodeService(EXERCICE.du(), LocalDate.of(2026, 6, 30))));
        Budget sien = budgetDe(locataire, relais, entrant, new PeriodeService(LocalDate.of(2026, 7, 1), EXERCICE.au()));
        budgets().ajouter(sien);

        // Act
        Page<BudgetVue> page = lectureBudgets().budgets(locataire, new CriteresBudgets(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), new PartBudget.DuPrestataire(entrant)), PREMIERE_PAGE);

        // Assert
        assertThat(page.total()).isEqualTo(1);
        assertThat(page.elements()).extracting(BudgetVue::id).containsExactly(sien.id().valeur());
    }

    @Test
    default void doitNeListerQueLesEcrituresQueCouvreUnePeriodeDUnBudgetDuPrestataireSurLeMemeSite() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        SiteId relais = FinanceFabrique.site();
        SiteId ailleurs = FinanceFabrique.site();
        UUID entrant = UUID.randomUUID();
        budgets().ajouter(budgetDe(locataire, relais, UUID.randomUUID(), new PeriodeService(EXERCICE.du(), LocalDate.of(2026, 6, 30))));
        budgets().ajouter(budgetDe(locataire, relais, entrant, new PeriodeService(LocalDate.of(2026, 7, 1), EXERCICE.au())));
        LocataireId autreTenant = FinanceFabrique.locataire();
        budgets().ajouter(budgetDe(autreTenant, relais, entrant, PeriodeService.exercice(EXERCICE)));
        Ecriture premierJour = BudgetsFabrique.ecriture(locataire, new Ecriture.Imputation(relais, LocalDate.of(2026, 7, 1)),
                NatureEcriture.COMPTE_A_PAYER, "10");
        journal().inscrire(locataire, List.of(premierJour,
                BudgetsFabrique.ecriture(locataire, new Ecriture.Imputation(relais, LocalDate.of(2026, 6, 30)), NatureEcriture.COMPTE_A_PAYER, "20"),
                BudgetsFabrique.ecriture(locataire, new Ecriture.Imputation(ailleurs, LocalDate.of(2026, 8, 3)), NatureEcriture.COMPTE_A_PAYER, "30")));

        // Act
        Page<EcritureVue> page = lectureEcritures().ecritures(locataire, new CriteresEcritures(EXERCICE, Optional.empty(), Optional.empty(),
                Optional.empty(), new PartBudget.DuPrestataire(entrant)), PREMIERE_PAGE);

        // Assert
        assertThat(page.total()).isEqualTo(1);
        assertThat(page.elements()).extracting(EcritureVue::id).containsExactly(premierJour.id().valeur());
    }

    @Test
    default void doitNeListerAucunCompteAPayerDateHorsDesPeriodesDuPrestataire() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        FactureFournisseur facture = facture(locataire, "F-2026-0103");
        factures().ajouter(facture);
        UUID entrant = UUID.randomUUID();
        budgets().ajouter(budgetDe(locataire, facture.entete().site(), entrant, new PeriodeService(EXERCICE.du(),
                ControlePrixFabrique.JOUR.minusDays(1))));

        // Act
        Page<CompteAPayerVue> comptes = lectureEcritures().comptesAPayer(locataire, new CriteresEcritures(EXERCICE, Optional.empty(),
                Optional.empty(), Optional.empty(), new PartBudget.DuPrestataire(entrant)), PREMIERE_PAGE);

        // Assert
        assertThat(comptes.total()).isZero();
        assertThat(comptes.elements()).isEmpty();
    }

    @Test
    default void doitListerLeCompteAPayerDateDansLaPeriodeDuPrestataire() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        FactureFournisseur facture = facture(locataire, "F-2026-0104");
        factures().ajouter(facture);
        UUID entrant = UUID.randomUUID();
        budgets().ajouter(budgetDe(locataire, facture.entete().site(), entrant, new PeriodeService(ControlePrixFabrique.JOUR, EXERCICE.au())));

        // Act
        Page<CompteAPayerVue> comptes = lectureEcritures().comptesAPayer(locataire, new CriteresEcritures(EXERCICE, Optional.empty(),
                Optional.empty(), Optional.empty(), new PartBudget.DuPrestataire(entrant)), PREMIERE_PAGE);

        // Assert
        assertThat(comptes.total()).isEqualTo(1);
        assertThat(comptes.elements()).extracting(CompteAPayerVue::factureId).containsExactly(facture.id().valeur());
    }

    private static FactureFournisseur facture(LocataireId locataire, String numero) {
        return ControlePrixFabrique.facture(locataire, ControlePrixFabrique.entete(numero, ControlePrixFabrique.JOUR,
                ControlePrixFabrique.Destination.nouvelle()), List.of(ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "3", "92")));
    }
}
