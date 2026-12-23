package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresEcritures;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ImputationsEnEchecLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TauxChangeLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetExerciceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FournisseurFactureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TauxChangeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.PieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TauxChange;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.DemandeAjustementRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PiecesJointesRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PrevisionnelRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TauxChangeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.RegularisationAchat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltreFactures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FormatPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NomPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PieceJointeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrevisionnelSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SoldeFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceTaux;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxChangeId;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lectures du module finance contre PostgreSQL réel (VF-73) : nombre de requêtes des listes et des lectures agrégées, un essai par
 * lecture ; valeurs des agrégats que l'ancien SQL tirait de {@code FILTER}, de {@code LEFT JOIN LATERAL} et de {@code DISTINCT ON}.
 * Joués avant et après la réécriture en HQL (les requêtes natives passaient déjà par Hibernate : leurs comptes sont mesurés de même).
 */
class LecturesFinancePostgresTest extends IntegrationPostgres {

    private static final Pagination PAGE = new Pagination(1, 20);
    private static final LocalDate LUNDI = LocalDate.of(2026, 3, 2);
    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId site = new SiteId(UUID.randomUUID());

    @Autowired
    private BudgetRepository budgets;
    @Autowired
    private JournalRepository journal;
    @Autowired
    private PrevisionnelRepository previsionnels;
    @Autowired
    private FactureRepository factures;
    @Autowired
    private DemandeAjustementRepository demandes;
    @Autowired
    private PiecesJointesRepository pieces;
    @Autowired
    private ImputationsEnEchecRepository imputations;
    @Autowired
    private TauxChangeRepository taux;
    @Autowired
    private BudgetsLecture lectureBudgets;
    @Autowired
    private EcrituresLecture lectureEcritures;
    @Autowired
    private ControlePrixLecture lectureControle;
    @Autowired
    private ImputationsEnEchecLecture lectureImputations;
    @Autowired
    private TauxChangeLecture lectureTaux;
    @Autowired
    private EntityManagerFactory fabriqueEntites;

    private Statistics mesures;

    @BeforeEach
    void mesurerLesRequetes() {
        mesures = fabriqueEntites.unwrap(SessionFactory.class).getStatistics();
        mesures.setStatisticsEnabled(true);
    }

    @AfterEach
    void arreterLaMesure() {
        mesures.setStatisticsEnabled(false);
    }

    @Test
    void doitLireUnePageDeBudgetsEnDeuxRequetes() {
        // Arrange
        budgets.ajouter(BudgetsFabrique.brouillon(locataire, site));
        budgets.ajouter(BudgetsFabrique.approuve(locataire, new SiteId(UUID.randomUUID())));
        mesures.clear();

        // Act
        lectureBudgets.budgets(locataire, CriteresBudgets.pourControleInterne(Optional.of(BudgetsFabrique.EXERCICE), Optional.empty(), Optional.empty(),
                Optional.of(Set.of(site))), PAGE);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitLireLesBudgetsDeLExerciceEnUneRequete() {
        // Arrange
        budgets.ajouter(BudgetsFabrique.approuve(locataire, site));
        budgets.ajouter(BudgetsFabrique.brouillon(locataire, new SiteId(UUID.randomUUID())));
        mesures.clear();

        // Act
        lectureBudgets.budgetsExercice(locataire, BudgetsFabrique.EXERCICE);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitDonnerLesMontantsDeLaDerniereRevisionApprouveeQuandUneRevisionPlusRecenteEstEnBrouillon() {
        // Arrange
        Budget budget = BudgetsFabrique.approuve(locataire, site);
        budgets.ajouter(budget);
        budget.reviser(BudgetsFabrique.mensuel("12000"), FinanceFabrique.modification(1, BudgetsFabrique.AUTEUR));
        budgets.enregistrer(budget, new VersionAgregat(1));

        // Act
        List<BudgetExerciceVue> exercice = lectureBudgets.budgetsExercice(locataire, BudgetsFabrique.EXERCICE);

        // Assert
        assertThat(exercice).singleElement().satisfies(vue -> {
            assertThat(vue.etat().name()).isEqualTo("BROUILLON");
            assertThat(vue.approuve()).hasValueSatisfying(montants -> assertThat(montants.mois())
                    .allSatisfy(mois -> assertThat(mois).isEqualByComparingTo("10000")));
        });
    }

    @Test
    void doitRelireLeDetailDUnBudgetEnDeuxRequetes() {
        // Arrange
        Budget budget = BudgetsFabrique.approuve(locataire, site);
        budgets.ajouter(budget);
        mesures.clear();

        // Act
        lectureBudgets.budget(locataire, budget.id());

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitCumulerLeJournalParSiteEnUneRequete() {
        // Arrange
        CriteresFenetre fenetre = journalDeDeuxEcritures();
        mesures.clear();

        // Act
        lectureEcritures.cumulsParSite(locataire, fenetre);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitCumulerLeJournalParJourEnUneRequete() {
        // Arrange
        CriteresFenetre fenetre = journalDeDeuxEcritures();
        mesures.clear();

        // Act
        lectureEcritures.cumulsParJour(locataire, fenetre);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitCumulerLeJournalParSiteEtJourEnUneRequete() {
        // Arrange
        CriteresFenetre fenetre = journalDeDeuxEcritures();
        mesures.clear();

        // Act
        lectureEcritures.cumulsParSiteEtJour(locataire, fenetre);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitLireUnePageDEcrituresEnDeuxRequetes() {
        // Arrange
        journal.inscrire(locataire, List.of(BudgetsFabrique.ecriture(locataire, site, NatureEcriture.ENGAGEMENT, "100")));
        mesures.clear();

        // Act
        lectureEcritures.ecritures(locataire, CriteresEcritures.pourControleInterne(BudgetsFabrique.EXERCICE, Optional.of(site), Optional.empty(),
                Optional.empty()), PAGE);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitLireUnePageDeComptesAPayerEnDeuxRequetes() {
        // Arrange
        factures.ajouter(facture("F-2026-0301", ControlePrixFabrique.Destination.nouvelle()));
        mesures.clear();

        // Act
        lectureEcritures.comptesAPayer(locataire, CriteresEcritures.pourControleInterne(BudgetsFabrique.EXERCICE, Optional.empty(), Optional.empty(),
                Optional.empty()), PAGE);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitLireLesPrevisionnelsEnUneRequete() {
        // Arrange
        previsionnels.inscrire(locataire, new PrevisionnelSaisi(site, SemaineIso.de(LUNDI), new BigDecimal("60000"),
                new Acte(new Acteur("gerant"), LE), Optional.empty()));
        mesures.clear();

        // Act
        lectureEcritures.previsionnels(locataire, new CriteresFenetre(LUNDI, LUNDI.plusDays(6), Set.of(site)),
                new PartBudget.SiteEntier());

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitSommerLEngageDUneCommandeSurSesEcrituresDeLaNature() {
        // Arrange
        UUID commande = engagementDe264Moins64();

        // Act
        RegularisationAchat.Inscrit inscrit = journal.inscritAchat(locataire, new CommandeId(commande));

        // Assert
        assertThat(inscrit.engage()).isEqualByComparingTo("200");
    }

    @Test
    void doitRendreZeroAPayerPourUneCommandeSansEcritureDeCetteNature() {
        // Arrange
        UUID commande = engagementDe264Moins64();

        // Act
        RegularisationAchat.Inscrit inscrit = journal.inscritAchat(locataire, new CommandeId(commande));

        // Assert
        assertThat(inscrit.aPayer()).isZero();
    }

    @Test
    void doitRendreUnDeboursNulPourUneFactureSansDebours() {
        // Arrange
        FactureFournisseur facture = facture("F-2026-0310", ControlePrixFabrique.Destination.nouvelle());
        factures.ajouter(facture);

        // Act
        Optional<SoldeFacture> solde = journal.solde(locataire, facture.id());

        // Assert
        assertThat(solde).hasValueSatisfying(lu -> assertThat(lu.debourse()).isZero());
    }

    @Test
    void doitRendreUnTauxEntierSansZeroNiNotationExponentielle() {
        // Arrange
        taux.ajouter(new TauxChange(new TauxChangeId(UUID.randomUUID()), locataire, new Devise("USD"), LUNDI, new BigDecimal("10"),
                new TauxChange.Origine(SourceTaux.SAISIE, new Acte(new Acteur("admin"), LE))));

        // Act
        Page<TauxChangeVue> page = lectureTaux.taux(locataire, Optional.of(new Devise("USD")), PAGE);

        // Assert
        assertThat(page.elements()).extracting(vue -> vue.taux().toPlainString()).containsExactly("10");
    }

    @Test
    void doitLireUnePageDeDemandesEnDeuxRequetes() {
        // Arrange
        FactureFournisseur facture = facture("F-2026-0302", ControlePrixFabrique.Destination.nouvelle());
        factures.ajouter(facture);
        demandes.ajouter(demande(facture, 1));
        mesures.clear();

        // Act
        lectureControle.demandes(locataire, new CriteresDemandes(Optional.empty(), Optional.empty(), Optional.empty(), false), PAGE);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitLireLesLignesDemandeesDesFacturesEnUneRequete() {
        // Arrange
        FactureFournisseur facture = facture("F-2026-0303", ControlePrixFabrique.Destination.nouvelle());
        factures.ajouter(facture);
        demandes.ajouter(demande(facture, 1));
        mesures.clear();

        // Act
        lectureControle.lignesDemandees(locataire, Set.of(facture.id(), new FactureId(UUID.randomUUID())));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitLireLesFournisseursFacturesEnUneRequete() {
        // Arrange
        factures.ajouter(facture("F-2026-0304", ControlePrixFabrique.Destination.nouvelle()));
        mesures.clear();

        // Act
        lectureControle.fournisseurs(locataire);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitNommerChaqueFournisseurFactureDuNomDeSaFactureLaPlusRecemmentSaisie() {
        // Arrange
        ControlePrixFabrique.Destination destination = ControlePrixFabrique.Destination.nouvelle();
        factures.ajouter(facture("F-2026-0305", destination));
        factures.ajouter(ControlePrixFabrique.facture(locataire, new FactureFournisseur.Entete(new FactureFournisseur.Emission(
                        new NumeroFacture("F-2026-0306"), ControlePrixFabrique.JOUR),
                destination.fournisseur(), "Distribution Nord renommée (fictive)", destination.site(),
                new CommandeRattachee(UUID.randomUUID(), "C-2026-0005"), Devise.CAD),
                List.of(ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "3", "92")),
                TauxApplique.identite(Devise.CAD, ControlePrixFabrique.JOUR)));
        proprietaire().sql("UPDATE finance.facture SET saisie_le = saisie_le + interval '1 hour' WHERE locataire_id = :locataire "
                + "AND numero = 'F-2026-0306'").param("locataire", locataire.valeur()).update();

        // Act
        List<FournisseurFactureVue> fournisseurs = lectureControle.fournisseurs(locataire);

        // Assert
        assertThat(fournisseurs).singleElement().extracting(FournisseurFactureVue::nom).isEqualTo("Distribution Nord renommée (fictive)");
    }

    @Test
    void doitDepartagerDeuxFacturesSaisiesAuMemeInstantParLeurIdentifiant() {
        // Arrange
        // Identifiants fixés qui ne diffèrent que par leur dernier octet (…01 < …02) : le départage en dépend.
        UUID fournisseur = UUID.randomUUID();
        facturer(UUID.fromString("00000000-0000-0000-0000-000000000002"), fournisseur, "Nom de la seconde (fictif)");
        facturer(UUID.fromString("00000000-0000-0000-0000-000000000001"), fournisseur, "Nom de la première (fictif)");

        // Act
        List<FournisseurFactureVue> fournisseurs = lectureControle.fournisseurs(locataire);

        // Assert
        assertThat(fournisseurs).singleElement().extracting(FournisseurFactureVue::nom).isEqualTo("Nom de la première (fictif)");
    }

    @Test
    void doitLireLesFacturesDUneSemaineEtLeursLignesEnDeuxRequetes() {
        // Arrange
        ControlePrixFabrique.Destination destination = ControlePrixFabrique.Destination.nouvelle();
        factures.ajouter(facture("F-2026-0307", destination));
        factures.ajouter(facture("F-2026-0308", destination));
        mesures.clear();

        // Act
        factures.deLaSemaine(locataire, new FiltreFactures(SemaineIso.de(ControlePrixFabrique.JOUR), Optional.empty(), Optional.empty(),
                300));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitLireUnePageDImputationsEnDeuxRequetes() {
        // Arrange
        imputations.consigner(ImputationEnEchec.consigner(new ImputationEnEchecId(UUID.randomUUID()), locataire,
                new FaitBudgetaire.Achat(UUID.randomUUID(), SourceEcriture.RECEPTION, UUID.randomUUID(), Optional.empty()),
                new ImputationEnEchec.Echec("Panne", LE)));
        mesures.clear();

        // Act
        lectureImputations.imputations(locataire, Optional.empty(), PAGE);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitReserverLesImputationsDuesEtLeursLignesEnTroisRequetes() {
        // Arrange
        imputations.consigner(ImputationEnEchec.consigner(new ImputationEnEchecId(UUID.randomUUID()), locataire,
                new FaitBudgetaire.Achat(UUID.randomUUID(), SourceEcriture.RECEPTION, UUID.randomUUID(), Optional.empty()),
                new ImputationEnEchec.Echec("Panne", LE)));
        mesures.clear();

        // Act
        imputations.reserverDues(locataire, LE.plus(Duration.ofHours(1)), Duration.ofMinutes(5), 50);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(3);
    }

    @Test
    void doitLireUnePageDeTauxEnDeuxRequetes() {
        // Arrange
        taux.ajouter(new TauxChange(new TauxChangeId(UUID.randomUUID()), locataire, new Devise("USD"), LUNDI, new BigDecimal("1.35"),
                new TauxChange.Origine(SourceTaux.SAISIE, new Acte(new Acteur("admin"), LE))));
        mesures.clear();

        // Act
        lectureTaux.taux(locataire, Optional.of(new Devise("USD")), PAGE);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitListerLesPiecesJointesDUneDemandeEnUneRequete() {
        // Arrange
        FactureFournisseur facture = facture("F-2026-0309", ControlePrixFabrique.Destination.nouvelle());
        factures.ajouter(facture);
        DemandeAjustement demande = demande(facture, 1);
        demandes.ajouter(demande);
        pieces.ajouter(new PieceJointe(locataire, demande.id(), new PieceJointeId(UUID.randomUUID()), new PieceJointe.Fichier(
                new NomPieceJointe("facture.pdf"), FormatPieceJointe.PDF, 1024, "a".repeat(64)),
                new PieceJointe.Depot(new Acteur("acheteur"), LE)));
        mesures.clear();

        // Act
        pieces.lister(locataire, demande.id());

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    private FactureFournisseur facture(String numero, ControlePrixFabrique.Destination destination) {
        return ControlePrixFabrique.facture(locataire, ControlePrixFabrique.entete(numero, ControlePrixFabrique.JOUR, destination),
                List.of(ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "3", "92")));
    }

    private DemandeAjustement demande(FactureFournisseur facture, int rang) {
        return ControlePrixFabrique.demande(locataire, facture, rang,
                List.of(ControlePrixFabrique.ajustement(facture.lignes().getFirst().denree(), "12.00")));
    }

    /** Un engagement et un compte à payer du site, dans la semaine du lundi d'essai ; rend cette fenêtre. */
    private CriteresFenetre journalDeDeuxEcritures() {
        journal.inscrire(locataire, List.of(BudgetsFabrique.ecriture(locataire, site, NatureEcriture.ENGAGEMENT, "100"),
                BudgetsFabrique.ecriture(locataire, site, NatureEcriture.COMPTE_A_PAYER, "40")));
        return new CriteresFenetre(LUNDI, LUNDI.plusDays(6), Set.of(site));
    }

    /** Engagement de 264 puis régularisation de -64 sur une même commande, sans écriture à payer ; rend la commande. */
    private UUID engagementDe264Moins64() {
        UUID commande = UUID.randomUUID();
        journal.inscrire(locataire, List.of(
                BudgetsFabrique.achat(locataire, site, new BudgetsFabrique.Achat(SourceEcriture.COMMANDE, NatureEcriture.ENGAGEMENT, "264",
                        commande, Optional.empty())),
                BudgetsFabrique.achat(locataire, site, new BudgetsFabrique.Achat(SourceEcriture.RECEPTION, NatureEcriture.ENGAGEMENT, "-64",
                        commande, Optional.empty()))));
        return commande;
    }

    /** Facture d'identifiant fixé, saisie au même instant que les autres ({@link #LE}). */
    private void facturer(UUID id, UUID fournisseur, String nom) {
        proprietaire().sql("""
                INSERT INTO finance.facture (locataire_id, id, numero, date_facture, fournisseur_id, fournisseur_nom, site_id, commande_id,
                                             commande_numero, devise, saisie_par, saisie_le, devise_tenue, taux, taux_date_effet)
                VALUES (:locataire, :id, :numero, :jour, :fournisseur, :nom, :site, :commande, 'C-2026-0009', 'CAD', 'essai', :le, 'CAD', 1,
                        :jour)""").param("locataire", locataire.valeur()).param("id", id).param("numero", "F-" + id.toString().substring(30))
                .param("jour", LUNDI).param("fournisseur", fournisseur).param("nom", nom).param("site", site.valeur())
                .param("commande", UUID.randomUUID()).param("le", Timestamp.from(LE)).update();
    }
}
