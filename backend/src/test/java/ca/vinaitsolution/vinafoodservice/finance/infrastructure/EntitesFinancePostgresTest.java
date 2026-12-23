package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.PieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TauxChange;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.DemandeAjustementRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosDemandeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosTransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresBudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PiecesJointesRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PrevisionnelRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TauxChangeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FormatPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NomPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PieceJointeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrevisionnelSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseDemandes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilDoubleControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceTaux;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxChangeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;
import ca.vinaitsolution.vinafoodservice.finance.doublure.BudgetsFabrique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.BudgetJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.CompteurDemandeJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.CompteurTransfertJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.DemandeAjustementJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.EcritureJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.FactureJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.ImputationEnEchecJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.LigneAjustementJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.LigneFactureJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.LigneImputationEnEchecJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.MontantBudgetJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.ParametresBudgetJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.ParametresControleJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.PieceJointeDemandeJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.PrevisionnelSaisiJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.RevisionBudgetJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.TauxChangeJpa;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Entités JPA ajoutées au module finance par VF-73 (ADR 0189) : chaque table écrite par les adaptateurs HQL se relit par son entité
 * (correspondance des colonnes et de la clé composée), dans le tenant qui l'a écrite seulement (RLS forcée, portée du tenant).
 */
class EntitesFinancePostgresTest extends IntegrationPostgres {

    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");
    private static final LocalDate LUNDI = LocalDate.of(2026, 3, 2);
    private static final Acteur AUTEUR = new Acteur("gestion-contrats");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId site = new SiteId(UUID.randomUUID());

    @Autowired
    private BudgetRepository budgets;
    @Autowired
    private ParametresBudgetRepository parametresBudget;
    @Autowired
    private ParametresControleRepository parametresControle;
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
    private NumerosDemandeRepository numerosDemande;
    @Autowired
    private NumerosTransfertRepository numerosTransfert;
    @Autowired
    private ImputationsEnEchecRepository imputations;
    @Autowired
    private TauxChangeRepository taux;
    @Autowired
    private EntityManager entites;
    @Autowired
    private PorteeLocataire portee;
    @Autowired
    private TransactionTemplate transaction;

    @BeforeEach
    void ecrireChaqueTable() {
        budgets.ajouter(BudgetsFabrique.approuve(locataire, site));
        ParametresBudget seuils = ParametresBudget.parDefaut(locataire);
        seuils.remplacer(new SeuilsBudget(BigDecimal.valueOf(3), BigDecimal.valueOf(8)), FinanceFabrique.modification(0, AUTEUR));
        parametresBudget.enregistrer(seuils, VersionAgregat.INITIALE);
        ParametresControle reglages = ParametresControle.parDefaut(locataire);
        reglages.remplacer(new ParametresControle.Reglages(new ToleranceEcart(BigDecimal.ONE, BigDecimal.valueOf(5)),
                SeuilDoubleControle.AUCUN, ReponseDemandes.LES_DEUX), ControlePrixFabrique.modification(0, AUTEUR));
        parametresControle.enregistrer(reglages, VersionAgregat.INITIALE);
        journal.inscrire(locataire, List.of(BudgetsFabrique.ecriture(locataire, site, NatureEcriture.ENGAGEMENT, "100")));
        previsionnels.inscrire(locataire, new PrevisionnelSaisi(site, SemaineIso.de(LUNDI), new BigDecimal("60000"), new Acte(AUTEUR, LE),
                Optional.empty()));
        FactureFournisseur facture = ControlePrixFabrique.facture(locataire, ControlePrixFabrique.entete("F-2026-0401", ControlePrixFabrique.JOUR,
                ControlePrixFabrique.Destination.nouvelle()), List.of(ControlePrixFabrique.ligne(ControlePrixFabrique.denree(), "3", "92")));
        factures.ajouter(facture);
        DemandeAjustement demande = ControlePrixFabrique.demande(locataire, facture, 1,
                List.of(ControlePrixFabrique.ajustement(facture.lignes().getFirst().denree(), "12.00")));
        demandes.ajouter(demande);
        pieces.ajouter(new PieceJointe(locataire, demande.id(), new PieceJointeId(UUID.randomUUID()), new PieceJointe.Fichier(
                new NomPieceJointe("facture.pdf"), FormatPieceJointe.PDF, 1024, "a".repeat(64)), new PieceJointe.Depot(AUTEUR, LE)));
        numerosDemande.prochain(locataire, NatureAjustement.CREDIT, 2026);
        numerosTransfert.prochain(locataire, 2026);
        imputations.consigner(ImputationEnEchec.consigner(new ImputationEnEchecId(UUID.randomUUID()), locataire,
                new FaitBudgetaire.Ecritures(SourceEcriture.DEMANDE, UUID.randomUUID(), new FaitBudgetaire.Reference("CR-2026-0042",
                        LocalDate.of(2026, 12, 14), "CAD"), List.of(new FaitBudgetaire.Ligne(UUID.randomUUID(), NatureEcriture.AJUSTEMENT,
                        new BigDecimal("-12.50")))), new ImputationEnEchec.Echec("Panne", LE)));
        taux.ajouter(new TauxChange(new TauxChangeId(UUID.randomUUID()), locataire, new Devise("USD"), LUNDI, new BigDecimal("1.35"),
                new TauxChange.Origine(SourceTaux.SAISIE, new Acte(new Acteur("admin"), LE))));
    }

    @ParameterizedTest
    @ValueSource(classes = {BudgetJpa.class, RevisionBudgetJpa.class, MontantBudgetJpa.class, ParametresBudgetJpa.class, EcritureJpa.class,
        PrevisionnelSaisiJpa.class, FactureJpa.class, LigneFactureJpa.class, DemandeAjustementJpa.class, LigneAjustementJpa.class,
        CompteurDemandeJpa.class, CompteurTransfertJpa.class, ParametresControleJpa.class, PieceJointeDemandeJpa.class,
        ImputationEnEchecJpa.class, LigneImputationEnEchecJpa.class, TauxChangeJpa.class})
    void doitRelireLaLigneEcriteParSonEntiteDansSonTenant(Class<?> entite) {
        // Arrange
        LocataireId tenant = locataire;

        // Act
        List<?> lues = relire(tenant, entite);

        // Assert
        assertThat(lues).isNotEmpty().allSatisfy(lue -> assertThat(lue).isInstanceOf(entite));
    }

    @ParameterizedTest
    @ValueSource(classes = {BudgetJpa.class, EcritureJpa.class, FactureJpa.class, DemandeAjustementJpa.class, ImputationEnEchecJpa.class,
        TauxChangeJpa.class})
    void doitNeRienRelireDansUnAutreTenant(Class<?> entite) {
        // Arrange
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        List<?> lues = relire(autre, entite);

        // Assert
        assertThat(lues).isEmpty();
    }

    /** Toutes les lignes de l'entité visibles dans la portée du tenant : la RLS filtre, la requête ne filtre pas. */
    private List<?> relire(LocataireId tenant, Class<?> entite) {
        return transaction.execute(statut -> {
            portee.appliquer(tenant);
            return entites.createQuery("select e from " + entite.getSimpleName() + " e", entite).getResultList();
        });
    }
}
