package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresMouvements;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsOrigineLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PertesStockPubliees;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PrisesLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ValorisationInventairePubliee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.BilanLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DernierComptageVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PerteStockPublieeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.QuantiteOrigineVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockSiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.LotsFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ImputationsLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.RetraitCongelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.CongelationRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Comptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PeriodiciteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RaisonImputation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Valorisation;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lectures de l'inventaire contre PostgreSQL réel (VF-72) : valeurs agrégées (dernier coût entrant, stocks, bilans, quantités restantes,
 * derniers comptes, stock avant une perte), filtres, tris, départage à instants égaux et nombre de requêtes des listes, joués avant
 * et après la réécriture en HQL. Le nombre de requêtes, un essai par liste, est celui qu'Hibernate prépare : l'ancien accès par
 * {@code JdbcClient} y échappait, le filet joué avant n'en bornait donc que le maximum ; il est exact après la réécriture.
 */
class LecturesInventairePostgresTest extends IntegrationPostgres {

    private static final Instant T0 = InventaireFabrique.LE;
    private static final LocalDate JOUR = LotsFabrique.JOUR;
    private static final UUID PREMIER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private final LocataireId locataire = InventaireFabrique.locataire();
    private final SiteId site = InventaireFabrique.site();
    private final SiteId autreSite = InventaireFabrique.site();
    private final DenreeId farine = InventaireFabrique.denree();
    private final DenreeId sucre = InventaireFabrique.denree();
    private final UniteId kilo = InventaireFabrique.unite();

    @Autowired
    private MouvementRepository mouvements;
    @Autowired
    private MouvementsLecture lectureMouvements;
    @Autowired
    private MouvementsOrigineLecture parOrigine;
    @Autowired
    private LotRepository lots;
    @Autowired
    private LotsLecture lectureLots;
    @Autowired
    private CongelationRepository congelations;
    @Autowired
    private CongelationsLecture lectureCongelations;
    @Autowired
    private PriseInventaireRepository prises;
    @Autowired
    private PrisesLecture lecturePrises;
    @Autowired
    private ComptesHorsLigne horsLigne;
    @Autowired
    private PertesStockPubliees pertes;
    @Autowired
    private ValorisationInventairePubliee valorisation;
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

    // --- Journal des mouvements ---

    @Test
    void doitRetenirLeCoutDuDernierMouvementEntrantTransfertEntrantCompris() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "10", "2"), T0);
        ecrire(site, farine, new Ligne(NatureMouvement.TRANSFERT, "5", "3"), T0.plusSeconds(60));
        ecrire(site, farine, new Ligne(NatureMouvement.TRANSFERT, "-2", "9"), T0.plusSeconds(120));
        ecrire(site, farine, new Ligne(NatureMouvement.SORTIE_PRODUCTION, "-1", "7"), T0.plusSeconds(180));

        // Act
        Position position = mouvements.position(locataire, site, farine);

        // Assert
        assertThat(position.quantite()).isEqualByComparingTo("12");
        assertThat(position.valeur()).isEqualByComparingTo("10");
        assertThat(position.dernierCoutEntrant()).hasValueSatisfying(cout -> assertThat(cout).isEqualByComparingTo("3"));
    }

    @Test
    void doitTrancherParLIdentifiantDeuxEntreesDuMemeInstant() {
        // Arrange
        Ecriture memeInstant = new Ecriture(locataire, site, InventaireFabrique.CHEF, T0);
        mouvements.ajouter(mouvement(PREMIER, memeInstant, farine, new Ligne(NatureMouvement.ENTREE, "1", "4")));
        mouvements.ajouter(mouvement(SECOND, memeInstant, farine, new Ligne(NatureMouvement.ENTREE, "1", "6")));

        // Act
        Position position = mouvements.position(locataire, site, farine);

        // Assert
        assertThat(position.dernierCoutEntrant()).hasValueSatisfying(cout -> assertThat(cout).isEqualByComparingTo("6"));
    }

    @Test
    void doitRendreUnePositionSansCoutEntrantQuandLaDenreeNEstJamaisEntree() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.TRANSFERT, "-2", "9"), T0);

        // Act
        Position position = mouvements.position(locataire, site, farine);

        // Assert
        assertThat(position.quantite()).isEqualByComparingTo("-2");
        assertThat(position.dernierCoutEntrant()).isEmpty();
    }

    @Test
    void doitRendreLeDernierCoutEntrantDeChaqueDenreeDuSite() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "10", "2"), T0);
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "10", "2.5"), T0.plusSeconds(60));
        ecrire(site, sucre, new Ligne(NatureMouvement.ENTREE, "4", "1.25"), T0);
        ecrire(autreSite, sucre, new Ligne(NatureMouvement.ENTREE, "4", "8"), T0.plusSeconds(60));

        // Act
        Map<DenreeId, Position> positions = mouvements.positions(locataire, site);

        // Assert
        assertThat(positions).containsOnlyKeys(farine, sucre);
        assertThat(positions.get(farine).dernierCoutEntrant()).hasValueSatisfying(cout -> assertThat(cout).isEqualByComparingTo("2.5"));
        assertThat(positions.get(sucre).dernierCoutEntrant()).hasValueSatisfying(cout -> assertThat(cout).isEqualByComparingTo("1.25"));
        assertThat(positions.get(farine).valeur()).isEqualByComparingTo("45");
    }

    @Test
    void doitLireLesPositionsDePlusieursSites() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "10", "2"), T0);
        ecrire(site, farine, new Ligne(NatureMouvement.PERTE, "-3", "2"), T0.plusSeconds(60));
        ecrire(autreSite, sucre, new Ligne(NatureMouvement.ENTREE, "4", "1.5"), T0);

        // Act
        Map<SiteId, List<PositionVue>> parSite = lectureMouvements.positionsDesSites(locataire, Set.of(site, autreSite));

        // Assert
        assertThat(parSite).containsOnlyKeys(site, autreSite);
        assertThat(parSite.get(site)).singleElement().satisfies(vue -> {
            assertThat(vue.denreeId()).isEqualTo(farine.valeur());
            assertThat(vue.quantite()).isEqualByComparingTo("7");
            assertThat(vue.valeur()).isEqualByComparingTo("14");
        });
        assertThat(parSite.get(autreSite)).extracting(PositionVue::denreeId).containsExactly(sucre.valeur());
    }

    @Test
    void doitLireLesPositionsDesSeulesDenreesDemandees() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "10", "2"), T0);
        ecrire(site, sucre, new Ligne(NatureMouvement.ENTREE, "4", "1.5"), T0);

        // Act
        List<PositionVue> lues = lectureMouvements.positionsDesDenrees(locataire, site, Set.of(sucre));

        // Assert
        assertThat(lues).singleElement().satisfies(vue -> {
            assertThat(vue.denreeId()).isEqualTo(sucre.valeur());
            assertThat(vue.valeur()).isEqualByComparingTo("6");
        });
    }

    /** VF-87 : 2 502 denrées demandées, lues en trois lots de 1 000 au plus ; mêmes positions qu'une lecture en un lot. */
    @Test
    void doitLireLesPositionsDesDenreesParLotsCommeEnUneFois() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "10", "2"), T0);
        ecrire(site, sucre, new Ligne(NatureMouvement.ENTREE, "4", "1.5"), T0);
        Set<DenreeId> demandees = new HashSet<>(Set.of(farine, sucre));
        IntStream.range(0, 2_500).forEach(rang -> demandees.add(InventaireFabrique.denree()));
        List<PositionVue> enUneFois = lectureMouvements.positionsDesDenrees(locataire, site, Set.of(farine, sucre));

        // Act
        List<PositionVue> parLots = lectureMouvements.positionsDesDenrees(locataire, site, demandees);

        // Assert
        assertThat(enUneFois).hasSize(2);
        assertThat(parLots).containsExactlyInAnyOrderElementsOf(enUneFois);
    }

    @Test
    void doitCompterParSiteLesSeulesDenreesEnStockEtEnSommerLaValeur() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "10", "2"), T0);
        ecrire(site, sucre, new Ligne(NatureMouvement.ENTREE, "4", "1.5"), T0);
        ecrire(site, sucre, new Ligne(NatureMouvement.SORTIE_PRODUCTION, "-4", "1"), T0.plusSeconds(60));
        ecrire(autreSite, sucre, new Ligne(NatureMouvement.ENTREE, "2", "3"), T0);

        // Act
        List<StockSiteVue> stocks = lectureMouvements.stocks(locataire);

        // Assert
        assertThat(stocks).hasSize(2);
        assertThat(stocks).filteredOn(stock -> stock.siteId().equals(site.valeur())).singleElement().satisfies(stock -> {
            assertThat(stock.nombreDenrees()).isOne();
            assertThat(stock.valeur()).isEqualByComparingTo("22");
        });
        assertThat(stocks).filteredOn(stock -> stock.siteId().equals(autreSite.valeur())).singleElement()
                .satisfies(stock -> assertThat(stock.valeur()).isEqualByComparingTo("6"));
    }

    @Test
    void doitPaginerLesMouvementsFiltresParDenreeEtPeriode() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "1", "2"), T0.minusSeconds(1));
        MouvementInventaire debut = ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "2", "2"), T0);
        MouvementInventaire milieu = ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "3", "2"), T0.plusSeconds(60));
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "4", "2"), T0.plusSeconds(120));
        ecrire(site, sucre, new Ligne(NatureMouvement.ENTREE, "5", "2"), T0.plusSeconds(60));

        // Act
        Page<MouvementLuVue> page = lectureMouvements.mouvements(locataire, site, new CriteresMouvements(Optional.of(farine),
                Optional.of(T0), Optional.of(T0.plusSeconds(120))), new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(MouvementLuVue::id).containsExactly(milieu.id().valeur(), debut.id().valeur());
    }

    @Test
    void doitPaginerTousLesMouvementsDuSiteDuPlusRecentAuPlusAncien() {
        // Arrange
        MouvementInventaire ancien = ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "1", "2"), T0);
        ecrire(site, sucre, new Ligne(NatureMouvement.ENTREE, "1", "2"), T0.plusSeconds(60));
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "1", "2"), T0.plusSeconds(30));
        ecrire(autreSite, farine, new Ligne(NatureMouvement.ENTREE, "1", "2"), T0);

        // Act
        Page<MouvementLuVue> page = lectureMouvements.mouvements(locataire, site, new CriteresMouvements(Optional.empty(),
                Optional.empty(), Optional.empty()), new Pagination(2, 2));

        // Assert
        assertThat(page.total()).isEqualTo(3);
        assertThat(page.elements()).extracting(MouvementLuVue::id).containsExactly(ancien.id().valeur());
    }

    @Test
    void doitRelireUnMouvementAvecSonMotifEtSonOrigine() {
        // Arrange
        MouvementInventaire ajuste = InventaireFabrique.mouvement(new Ecriture(locataire, site, InventaireFabrique.CHEF, T0),
                InventaireFabrique.ajustement(farine, "-1"), new Valorisation(q("2"), q("-2")));
        mouvements.ajouter(ajuste);
        MouvementInventaire recu = ecrire(site, sucre, new Ligne(NatureMouvement.ENTREE, "1", "2"), T0.minusSeconds(60));

        // Act
        List<MouvementLuVue> lus = lectureMouvements.mouvements(locataire, site, new CriteresMouvements(Optional.empty(),
                Optional.empty(), Optional.empty()), new Pagination(1, 20)).elements();

        // Assert
        assertThat(lus).hasSize(2);
        assertThat(lus.getFirst().motifId()).isPresent();
        assertThat(lus.getFirst().commentaire()).contains("Bris constaté");
        assertThat(lus.getFirst().origine()).isEmpty();
        assertThat(lus.getFirst().survenuLe()).isEqualTo(T0);
        assertThat(lus.get(1).origine()).isEqualTo(recu.demande().justification().origine());
        assertThat(lus.get(1).motifId()).isEmpty();
    }

    @Test
    void doitSommerLeBilanParDenreeNatureEtSigne() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.TRANSFERT, "5", "2"), T0);
        ecrire(site, farine, new Ligne(NatureMouvement.TRANSFERT, "3", "2"), T0.plusSeconds(10));
        ecrire(site, farine, new Ligne(NatureMouvement.TRANSFERT, "-2", "2"), T0.plusSeconds(20));

        // Act
        List<BilanLuVue> bilan = lectureMouvements.bilan(locataire, site, new CriteresMouvements(Optional.empty(), Optional.empty(),
                Optional.empty()));

        // Assert
        assertThat(bilan).hasSize(2);
        assertThat(bilan).filteredOn(ligne -> ligne.signe() == 1).singleElement().satisfies(ligne -> {
            assertThat(ligne.nature()).isEqualTo(NatureMouvement.TRANSFERT);
            assertThat(ligne.quantite()).isEqualByComparingTo("8");
            assertThat(ligne.valeur()).isEqualByComparingTo("16");
        });
        assertThat(bilan).filteredOn(ligne -> ligne.signe() == -1).singleElement()
                .satisfies(ligne -> assertThat(ligne.quantite()).isEqualByComparingTo("-2"));
    }

    @Test
    void doitSommerLaValeurDesEcartsDUnePrise() {
        // Arrange
        UUID prise = UUID.randomUUID();
        ecrireAvecOrigine(farine, "-1", new OrigineMouvement(TypeOrigine.PRISE, prise));
        ecrireAvecOrigine(sucre, "2", new OrigineMouvement(TypeOrigine.PRISE, prise));
        ecrireAvecOrigine(sucre, "5", new OrigineMouvement(TypeOrigine.PRISE, UUID.randomUUID()));

        // Act
        Optional<BigDecimal> valeur = lectureMouvements.valeurDesEcarts(locataire, new PriseId(prise));

        // Assert
        assertThat(valeur).hasValueSatisfying(somme -> assertThat(somme).isEqualByComparingTo("1"));
    }

    @Test
    void doitNeRendreAucuneValeurDEcartsPourUnePriseSansMouvement() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "1", "2"), T0);

        // Act
        Optional<BigDecimal> valeur = lectureMouvements.valeurDesEcarts(locataire, new PriseId(UUID.randomUUID()));

        // Assert
        assertThat(valeur).isEmpty();
    }

    @Test
    void doitTenirUnMouvementSansOrigineCommeHorsDeLOrigineDemandee() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.SORTIE_PRODUCTION, "-1", "2"), T0);

        // Act
        boolean hors = mouvements.aUnMouvementHors(locataire, site, TypeOrigine.REPRISE);

        // Assert
        assertThat(hors).isTrue();
    }

    @Test
    void doitSommerLesQuantitesDUneOrigineParDenree() {
        // Arrange
        OrigineMouvement origine = new OrigineMouvement(TypeOrigine.PRODUCTION, UUID.randomUUID());
        ecrireAvecOrigine(farine, "-1.5", origine);
        ecrireAvecOrigine(sucre, "-2", origine);
        ecrireAvecOrigine(sucre, "-9", new OrigineMouvement(TypeOrigine.PRODUCTION, UUID.randomUUID()));

        // Act
        Map<DenreeId, QuantiteOrigineVue> quantites = parOrigine.quantites(locataire, site, origine);

        // Assert
        assertThat(quantites).containsOnlyKeys(farine, sucre);
        assertThat(quantites.get(farine).quantite()).isEqualByComparingTo("-1.5");
        assertThat(quantites.get(farine).unite()).isEqualTo(kilo);
    }

    // --- Lots ---

    @Test
    void doitPaginerLesLotsEnStockParPeremptionPuisCreation() {
        // Arrange
        Lot sansPeremption = lot(cree(site, T0), farine, numerote("SANS"), "1");
        Lot tardif = lot(cree(site, T0), farine, LotsFabrique.perimeLe(JOUR.plusDays(9)), "1");
        Lot tot = lot(cree(site, T0.plusSeconds(60)), sucre, LotsFabrique.perimeLe(JOUR), "1");
        Lot totAncien = lot(cree(site, T0), farine, LotsFabrique.perimeLe(JOUR), "2");
        Lot epuise = lot(cree(site, T0), farine, LotsFabrique.perimeLe(JOUR.minusDays(1)), "1");
        imputer(epuise, "-1");

        // Act
        Page<LotLuVue> page = lectureLots.lots(locataire, site, new CriteresLots(Optional.empty(), Optional.empty(), Optional.empty()),
                new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(4);
        assertThat(page.elements()).extracting(LotLuVue::id).containsExactly(totAncien.id().valeur(), tot.id().valeur(),
                tardif.id().valeur(), sansPeremption.id().valeur());
        assertThat(page.elements().getFirst().restant()).isEqualByComparingTo("2");
    }

    @Test
    void doitFiltrerLesLotsParDenreeEtNumeroSansEgardALaCasse() {
        // Arrange
        Lot cherche = lot(cree(site, T0), farine, numerote("Ab-2026-X"), "1");
        lot(cree(site, T0), sucre, numerote("AB-2026-Y"), "1");
        lot(cree(site, T0), farine, numerote("ZZ-1"), "1");

        // Act
        Page<LotLuVue> page = lectureLots.lots(locataire, site, new CriteresLots(Optional.of(farine), Optional.empty(),
                Optional.of("b-2026")), new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isOne();
        assertThat(page.elements()).extracting(LotLuVue::id).containsExactly(cherche.id().valeur());
        assertThat(page.elements().getFirst().numero()).contains("Ab-2026-X");
    }

    @Test
    void doitFiltrerLesLotsPerimesAuPlusTardALHorizon() {
        // Arrange
        Lot avant = lot(cree(site, T0), farine, LotsFabrique.perimeLe(JOUR), "1");
        lot(cree(site, T0), farine, LotsFabrique.perimeLe(JOUR.plusDays(1)), "1");
        lot(cree(site, T0), farine, numerote("SANS"), "1");

        // Act
        Page<LotLuVue> page = lectureLots.lots(locataire, site, new CriteresLots(Optional.empty(), Optional.of(JOUR), Optional.empty()),
                new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isOne();
        assertThat(page.elements()).extracting(LotLuVue::id).containsExactly(avant.id().valeur());
    }

    @Test
    void doitBornerParSiteLesLotsAEcheance() {
        // Arrange
        Lot premier = lot(cree(site, T0), farine, LotsFabrique.perimeLe(JOUR.minusDays(2)), "1");
        Lot second = lot(cree(site, T0), farine, LotsFabrique.perimeLe(JOUR.minusDays(1)), "1");
        lot(cree(site, T0), farine, LotsFabrique.perimeLe(JOUR), "1");
        lot(cree(site, T0), farine, LotsFabrique.perimeLe(JOUR.plusDays(5)), "1");
        Lot epuise = lot(cree(autreSite, T0), farine, LotsFabrique.perimeLe(JOUR.minusDays(9)), "1");
        imputer(epuise, "-1");
        Lot ailleurs = lot(cree(autreSite, T0), sucre, LotsFabrique.perimeLe(JOUR), "3");

        // Act
        Map<SiteId, List<LotLuVue>> aEcheance = lectureLots.lotsAEcheance(locataire, Set.of(site, autreSite), JOUR, 2);

        // Assert
        assertThat(aEcheance).containsOnlyKeys(site, autreSite);
        assertThat(aEcheance.get(site)).extracting(LotLuVue::id).containsExactly(premier.id().valeur(), second.id().valeur());
        assertThat(aEcheance.get(autreSite)).extracting(LotLuVue::id).containsExactly(ailleurs.id().valeur());
        assertThat(aEcheance.get(autreSite).getFirst().restant()).isEqualByComparingTo("3");
    }

    // --- Registre de congélation ---

    @Test
    void doitPaginerLesInscriptionsEncoreAuCongelateurAvecLeurRestant() {
        // Arrange
        Ecriture ecriture = LotsFabrique.ecriture(locataire, site);
        Congelation entamee = LotsFabrique.surplus(ecriture, new SurplusId(UUID.randomUUID()), "10");
        congelations.ajouter(entamee);
        congelations.retirer(new RetraitCongelation(UUID.randomUUID(), entamee.id(), q("4"), ecriture));
        Congelation videe = LotsFabrique.surplus(ecriture, new SurplusId(UUID.randomUUID()), "3");
        congelations.ajouter(videe);
        congelations.retirer(new RetraitCongelation(UUID.randomUUID(), videe.id(), q("3"), ecriture));
        Lot lot = lot(cree(site, T0), farine, LotsFabrique.perimeLe(JOUR.plusDays(90)), "2.5");
        Congelation denree = LotsFabrique.denree(ecriture, lot, "2.5");
        congelations.ajouter(denree);

        // Act
        Page<CongelationLueVue> page = lectureCongelations.congelations(locataire, site, true, new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(CongelationLueVue::id).containsExactlyInAnyOrder(entamee.id().valeur(),
                denree.id().valeur());
        assertThat(page.elements()).filteredOn(vue -> vue.id().equals(entamee.id().valeur())).singleElement()
                .satisfies(vue -> assertThat(vue.quantites().restante()).isEqualByComparingTo("6"));
        assertThat(page.elements()).filteredOn(vue -> vue.id().equals(denree.id().valeur())).singleElement().satisfies(vue -> {
            assertThat(vue.quantites().restante()).isEqualByComparingTo("2.5");
            assertThat(vue.produit().numeroLot()).contains("L-2026-12");
        });
    }

    @Test
    void doitListerToutLeRegistreParDateLimiteQuandOnNeFiltrePas() {
        // Arrange
        Ecriture ecriture = LotsFabrique.ecriture(locataire, site);
        Congelation videe = LotsFabrique.surplus(ecriture, new SurplusId(UUID.randomUUID()), "3");
        congelations.ajouter(videe);
        congelations.retirer(new RetraitCongelation(UUID.randomUUID(), videe.id(), q("3"), ecriture));
        Congelation pleine = LotsFabrique.surplus(ecriture, new SurplusId(UUID.randomUUID()), "5");
        congelations.ajouter(pleine);

        // Act
        Page<CongelationLueVue> page = lectureCongelations.congelations(locataire, site, false, new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).filteredOn(vue -> vue.id().equals(videe.id().valeur())).singleElement()
                .satisfies(vue -> assertThat(vue.quantites().restante()).isEqualByComparingTo("0"));
        assertThat(page.elements()).allSatisfy(vue -> assertThat(vue.conservation().utiliserAuPlusTard()).isEqualTo(JOUR.plusMonths(3)));
    }

    @Test
    void doitBornerParSiteLesInscriptionsAEcheanceEncoreAuCongelateur() {
        // Arrange
        Ecriture ici = LotsFabrique.ecriture(locataire, site);
        congelations.ajouter(LotsFabrique.surplus(ici, new SurplusId(UUID.randomUUID()), "2"));
        Congelation videe = LotsFabrique.surplus(ici, new SurplusId(UUID.randomUUID()), "1");
        congelations.ajouter(videe);
        congelations.retirer(new RetraitCongelation(UUID.randomUUID(), videe.id(), q("1"), ici));
        congelations.ajouter(LotsFabrique.surplus(ici, new SurplusId(UUID.randomUUID()), "2"));
        congelations.ajouter(LotsFabrique.surplus(ici, new SurplusId(UUID.randomUUID()), "2"));
        Congelation ailleurs = LotsFabrique.surplus(LotsFabrique.ecriture(locataire, autreSite), new SurplusId(UUID.randomUUID()), "7");
        congelations.ajouter(ailleurs);

        // Act
        Map<SiteId, List<CongelationLueVue>> aEcheance = lectureCongelations.congelationsAEcheance(locataire, Set.of(site, autreSite),
                JOUR.plusMonths(3), 2);

        // Assert
        assertThat(aEcheance).containsOnlyKeys(site, autreSite);
        assertThat(aEcheance.get(site)).hasSize(2).extracting(CongelationLueVue::id).doesNotContain(videe.id().valeur());
        assertThat(aEcheance.get(autreSite)).extracting(CongelationLueVue::id).containsExactly(ailleurs.id().valeur());
    }

    // --- Prises d'inventaire ---

    @Test
    void doitPaginerLesPrisesAvecLeurDecompte() {
        // Arrange
        PriseInventaire ancienne = terminee(site, T0, Map.of(farine, "3"));
        PriseInventaire enCours = commencee(site, T0.plusSeconds(3600), List.of(farine, sucre, InventaireFabrique.denree()));
        prises.enregistrerLigne(enCours.compter(farine, new Ecart(q("1"), q("1")), SeuilEcart.PAR_DEFAUT, compte("1", true, T0)), farine);
        prises.enregistrerLigne(enCours.compter(sucre, new Ecart(q("2"), q("9")), SeuilEcart.PAR_DEFAUT, compte("2", false, T0)), sucre);

        // Act
        Page<PriseLueVue> page = lecturePrises.prises(locataire, site, new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(PriseLueVue::id).containsExactly(enCours.id().valeur(), ancienne.id().valeur());
        assertThat(page.elements().getFirst().decompte()).isEqualTo(new PriseLueVue.Decompte(2, 3, 1));
        assertThat(page.elements().getFirst().termineeLe()).isEmpty();
    }

    @Test
    void doitRendreLaPriseTermineeLaPlusRecenteDuSite() {
        // Arrange
        terminee(site, T0, Map.of(farine, "3"));
        PriseInventaire recente = terminee(site, T0.plusSeconds(3600), Map.of(farine, "4"));
        commencee(site, T0.plusSeconds(7200), List.of(farine));

        // Act
        Optional<PriseLueVue> derniere = lecturePrises.derniereTerminee(locataire, site);

        // Assert
        assertThat(derniere).hasValueSatisfying(vue -> {
            assertThat(vue.id()).isEqualTo(recente.id().valeur());
            assertThat(vue.termineeLe()).contains(T0.plusSeconds(3600 + 60));
            assertThat(vue.decompte()).isEqualTo(new PriseLueVue.Decompte(1, 1, 0));
        });
    }

    @Test
    void doitLireLaPriseEnCoursHorsLigneSansLesDenreesInconnuesDuCatalogue() {
        // Arrange
        terminee(site, T0, Map.of(farine, "3"));
        PriseInventaire enCours = commencee(site, T0.plusSeconds(3600), List.of(farine, sucre));

        // Act
        Optional<PriseHorsLigneVue> lue = horsLigne.priseEnCours(locataire, site.valeur().toString());

        // Assert
        assertThat(lue).hasValueSatisfying(vue -> {
            assertThat(vue.priseId()).isEqualTo(enCours.id().valeur());
            assertThat(vue.commenceeLe()).isEqualTo(T0.plusSeconds(3600));
            assertThat(vue.lignes()).as("denrées inconnues du catalogue du tenant : écartées").isEmpty();
        });
    }

    @Test
    void doitRendreLeDernierCompteTermineDeChaqueDenree() {
        // Arrange
        terminee(site, T0, Map.of(farine, "3", sucre, "8"));
        terminee(site, T0.plusSeconds(3600), Map.of(farine, "4"));
        PriseInventaire enCours = commencee(site, T0.plusSeconds(7200), List.of(farine));
        prises.enregistrerLigne(enCours.compter(farine, new Ecart(q("99"), q("1")), SeuilEcart.PAR_DEFAUT, compte("99", true, T0)), farine);

        // Act
        List<DernierComptageVue> derniers = lecturePrises.derniersComptages(locataire, site);

        // Assert
        assertThat(derniers).hasSize(2);
        assertThat(derniers).filteredOn(vue -> vue.denreeId().equals(farine.valeur())).singleElement().satisfies(vue -> {
            assertThat(vue.quantite()).isEqualByComparingTo("4");
            assertThat(vue.le()).isEqualTo(T0.plusSeconds(3600 + 60));
        });
        assertThat(derniers).filteredOn(vue -> vue.denreeId().equals(sucre.valeur())).singleElement()
                .satisfies(vue -> assertThat(vue.quantite()).isEqualByComparingTo("8"));
    }

    @Test
    void doitLireLesDerniersComptesDePlusieursSites() {
        // Arrange
        terminee(site, T0, Map.of(farine, "3"));
        terminee(site, T0.plusSeconds(3600), Map.of(farine, "4"));
        terminee(autreSite, T0, Map.of(sucre, "6"));

        // Act
        Map<SiteId, List<DernierComptageVue>> parSite = lecturePrises.derniersComptagesDesSites(locataire, Set.of(site, autreSite));

        // Assert
        assertThat(parSite).containsOnlyKeys(site, autreSite);
        assertThat(parSite.get(site)).singleElement().satisfies(vue -> assertThat(vue.quantite()).isEqualByComparingTo("4"));
        assertThat(parSite.get(autreSite)).singleElement().satisfies(vue -> assertThat(vue.denreeId()).isEqualTo(sucre.valeur()));
    }

    // --- Publications ---

    @Test
    void doitRendreLesPertesSuperieuresAuStockQuiLesPrecede() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "5", "2"), T0);
        MouvementInventaire excessive = ecrire(site, farine, new Ligne(NatureMouvement.PERTE, "-7", "2"), T0.plusSeconds(60));
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "10", "2"), T0.plusSeconds(120));
        ecrire(site, farine, new Ligne(NatureMouvement.PERTE, "-3", "2"), T0.plusSeconds(180));
        MouvementInventaire sansStock = ecrire(autreSite, sucre, new Ligne(NatureMouvement.PERTE, "-1", "2"), T0.plusSeconds(60));

        // Act
        Map<UUID, List<PerteStockPublieeVue>> lues = pertes.pertesSuperieuresAuStock(locataire, new PertesStockPubliees.Demande(
                Set.of(site.valeur(), autreSite.valeur()), T0, T0.plus(1, ChronoUnit.DAYS)));

        // Assert
        assertThat(lues).containsOnlyKeys(site.valeur(), autreSite.valeur());
        assertThat(lues.get(site.valeur())).singleElement().satisfies(perte -> {
            assertThat(perte.mouvementId()).isEqualTo(excessive.id().valeur());
            assertThat(perte.perdue()).isEqualByComparingTo("7");
            assertThat(perte.stockAvant()).isEqualByComparingTo("5");
            assertThat(perte.survenueLe()).isEqualTo(T0.plusSeconds(60));
        });
        assertThat(lues.get(autreSite.valeur())).singleElement().satisfies(perte -> {
            assertThat(perte.mouvementId()).isEqualTo(sansStock.id().valeur());
            assertThat(perte.stockAvant()).isEqualByComparingTo("0");
        });
    }

    @Test
    void doitCompterLeStockAnterieurAlaPeriodeAvantUnePerte() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "5", "2"), T0.minus(2, ChronoUnit.DAYS));
        ecrire(site, farine, new Ligne(NatureMouvement.PERTE, "-4", "2"), T0.minus(1, ChronoUnit.DAYS));
        MouvementInventaire perte = ecrire(site, farine, new Ligne(NatureMouvement.PERTE, "-2", "2"), T0.plusSeconds(60));

        // Act
        Map<UUID, List<PerteStockPublieeVue>> lues = pertes.pertesSuperieuresAuStock(locataire, new PertesStockPubliees.Demande(
                Set.of(site.valeur()), T0, T0.plus(1, ChronoUnit.DAYS)));

        // Assert
        assertThat(lues.get(site.valeur())).singleElement().satisfies(lue -> {
            assertThat(lue.mouvementId()).isEqualTo(perte.id().valeur());
            assertThat(lue.stockAvant()).isEqualByComparingTo("1");
        });
    }

    @Test
    void doitValoriserLeStockDeChaqueSiteAvantLaFin() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "5", "2"), T0);
        ecrire(site, farine, new Ligne(NatureMouvement.SORTIE_PRODUCTION, "-1", "2"), T0.plusSeconds(60));
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "100", "2"), T0.plusSeconds(120));
        ecrire(autreSite, sucre, new Ligne(NatureMouvement.ENTREE, "1", "3"), T0);

        // Act
        Map<UUID, BigDecimal> valeurs = valorisation.valeurs(locataire, Set.of(site.valeur(), autreSite.valeur()), T0.plusSeconds(120));

        // Assert
        assertThat(valeurs).containsOnlyKeys(site.valeur(), autreSite.valeur());
        assertThat(valeurs.get(site.valeur())).isEqualByComparingTo("8");
        assertThat(valeurs.get(autreSite.valeur())).isEqualByComparingTo("3");
    }

    @Test
    void doitNeConsommerQueLesSortiesDeProductionEtLesPertesDeLaFenetre() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "50", "2"), T0.minusSeconds(60));
        ecrire(site, farine, new Ligne(NatureMouvement.SORTIE_PRODUCTION, "-2", "2"), T0);
        ecrire(site, farine, new Ligne(NatureMouvement.PERTE, "-1", "2"), T0.plusSeconds(60));
        ecrire(site, farine, new Ligne(NatureMouvement.SORTIE_TRAITEUR, "-5", "2"), T0.plusSeconds(60));
        ecrire(site, farine, new Ligne(NatureMouvement.SORTIE_PRODUCTION, "-9", "2"), T0.plusSeconds(120));

        // Act
        Map<UUID, BigDecimal> consommations = valorisation.consommations(locataire, new ValorisationInventairePubliee.Fenetre(
                Set.of(site.valeur(), autreSite.valeur()), T0, T0.plusSeconds(120)));

        // Assert
        assertThat(consommations).containsOnlyKeys(site.valeur());
        assertThat(consommations.get(site.valeur())).isEqualByComparingTo("6");
    }

    // --- Départage à instants égaux ---

    @Test
    void doitPlacerAvantLEntreeDuMemeInstantLaPerteDIdentifiantMoindre() {
        // Arrange
        Ecriture memeInstant = new Ecriture(locataire, site, InventaireFabrique.CHEF, T0);
        mouvements.ajouter(mouvement(SECOND, memeInstant, farine, new Ligne(NatureMouvement.ENTREE, "5", "2")));
        mouvements.ajouter(mouvement(PREMIER, memeInstant, farine, new Ligne(NatureMouvement.PERTE, "-2", "2")));

        // Act
        Map<UUID, List<PerteStockPublieeVue>> lues = pertes.pertesSuperieuresAuStock(locataire, new PertesStockPubliees.Demande(
                Set.of(site.valeur()), T0, T0.plus(1, ChronoUnit.DAYS)));

        // Assert
        assertThat(lues.get(site.valeur())).singleElement().satisfies(perte -> {
            assertThat(perte.mouvementId()).isEqualTo(PREMIER);
            assertThat(perte.stockAvant()).isEqualByComparingTo("0");
        });
    }

    @Test
    void doitRetenirLeCompteDeLaPriseDIdentifiantMajeurEntreDeuxPrisesTermineesAuMemeInstant() {
        // Arrange
        terminee(new PriseId(SECOND), site, T0, Map.of(farine, "4"));
        terminee(new PriseId(PREMIER), site, T0, Map.of(farine, "3"));

        // Act
        List<DernierComptageVue> derniers = lecturePrises.derniersComptages(locataire, site);

        // Assert
        assertThat(derniers).singleElement().satisfies(vue -> assertThat(vue.quantite()).isEqualByComparingTo("4"));
    }

    // --- Nombre de requêtes des listes (CA-5) ---

    @Test
    void doitLireLaPositionDUneDenreeEnUneRequete() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "10", "2"), T0);
        mesures.clear();

        // Act
        mouvements.position(locataire, site, farine);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitLireLesPositionsDuSiteEnUneRequete() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "10", "2"), T0);
        ecrire(site, sucre, new Ligne(NatureMouvement.ENTREE, "4", "1"), T0);
        mesures.clear();

        // Act
        mouvements.positions(locataire, site);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitLireLesPositionsDePlusieursSitesEnUneRequete() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "10", "2"), T0);
        ecrire(autreSite, sucre, new Ligne(NatureMouvement.ENTREE, "4", "1"), T0);
        mesures.clear();

        // Act
        lectureMouvements.positionsDesSites(locataire, Set.of(site, autreSite));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitLireLesStocksDesSitesEnUneRequete() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "10", "2"), T0);
        ecrire(autreSite, sucre, new Ligne(NatureMouvement.ENTREE, "4", "1"), T0);
        mesures.clear();

        // Act
        lectureMouvements.stocks(locataire);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitLireUnePageDeMouvementsEnDeuxRequetes() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "1", "2"), T0);
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "2", "2"), T0.plusSeconds(60));
        mesures.clear();

        // Act
        lectureMouvements.mouvements(locataire, site, new CriteresMouvements(Optional.of(farine), Optional.of(T0),
                Optional.of(T0.plusSeconds(120))), new Pagination(1, 1));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitSommerLeBilanEnUneRequete() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.TRANSFERT, "5", "2"), T0);
        ecrire(site, farine, new Ligne(NatureMouvement.TRANSFERT, "-2", "2"), T0.plusSeconds(10));
        mesures.clear();

        // Act
        lectureMouvements.bilan(locataire, site, new CriteresMouvements(Optional.empty(), Optional.empty(), Optional.empty()));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitLireUnePageDeLotsEnDeuxRequetes() {
        // Arrange
        lot(cree(site, T0), farine, LotsFabrique.perimeLe(JOUR), "1");
        lot(cree(site, T0), sucre, LotsFabrique.perimeLe(JOUR), "2");
        mesures.clear();

        // Act
        lectureLots.lots(locataire, site, new CriteresLots(Optional.empty(), Optional.empty(), Optional.empty()), new Pagination(1, 1));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitLireLesLotsAEcheanceDePlusieursSitesEnUneRequete() {
        // Arrange
        lot(cree(site, T0), farine, LotsFabrique.perimeLe(JOUR), "1");
        lot(cree(autreSite, T0), sucre, LotsFabrique.perimeLe(JOUR), "2");
        mesures.clear();

        // Act
        lectureLots.lotsAEcheance(locataire, Set.of(site, autreSite), JOUR, 2);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitLireUnePageDInscriptionsEnDeuxRequetes() {
        // Arrange
        Ecriture ecriture = LotsFabrique.ecriture(locataire, site);
        congelations.ajouter(LotsFabrique.surplus(ecriture, new SurplusId(UUID.randomUUID()), "10"));
        congelations.ajouter(LotsFabrique.surplus(ecriture, new SurplusId(UUID.randomUUID()), "3"));
        mesures.clear();

        // Act
        lectureCongelations.congelations(locataire, site, true, new Pagination(1, 1));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitLireLesInscriptionsAEcheanceDePlusieursSitesEnUneRequete() {
        // Arrange
        congelations.ajouter(LotsFabrique.surplus(LotsFabrique.ecriture(locataire, site), new SurplusId(UUID.randomUUID()), "2"));
        congelations.ajouter(LotsFabrique.surplus(LotsFabrique.ecriture(locataire, autreSite), new SurplusId(UUID.randomUUID()), "7"));
        mesures.clear();

        // Act
        lectureCongelations.congelationsAEcheance(locataire, Set.of(site, autreSite), JOUR.plusMonths(3), 2);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitLireUnePageDePrisesEnDeuxRequetes() {
        // Arrange
        terminee(site, T0, Map.of(farine, "3"));
        commencee(site, T0.plusSeconds(3600), List.of(farine, sucre));
        mesures.clear();

        // Act
        lecturePrises.prises(locataire, site, new Pagination(1, 1));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitLireLaPriseEnCoursHorsLigneEnTroisRequetes() {
        // Arrange
        commencee(site, T0, List.of(farine, sucre));
        mesures.clear();

        // Act
        horsLigne.priseEnCours(locataire, site.valeur().toString());

        // Assert
        assertThat(mesures.getPrepareStatementCount()).as("prise, lignes, denrées du catalogue").isEqualTo(3);
    }

    @Test
    void doitLireLesDerniersComptesDePlusieursSitesEnUneRequete() {
        // Arrange
        terminee(site, T0, Map.of(farine, "3"));
        terminee(autreSite, T0, Map.of(sucre, "6"));
        mesures.clear();

        // Act
        lecturePrises.derniersComptagesDesSites(locataire, Set.of(site, autreSite));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitLireLesPertesSuperieuresAuStockEnUneRequete() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.PERTE, "-1", "2"), T0.plusSeconds(60));
        ecrire(autreSite, sucre, new Ligne(NatureMouvement.PERTE, "-1", "2"), T0.plusSeconds(60));
        mesures.clear();

        // Act
        pertes.pertesSuperieuresAuStock(locataire, new PertesStockPubliees.Demande(Set.of(site.valeur(), autreSite.valeur()), T0,
                T0.plus(1, ChronoUnit.DAYS)));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitValoriserLeStockDePlusieursSitesEnUneRequete() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.ENTREE, "5", "2"), T0);
        ecrire(autreSite, sucre, new Ligne(NatureMouvement.ENTREE, "1", "3"), T0);
        mesures.clear();

        // Act
        valorisation.valeurs(locataire, Set.of(site.valeur(), autreSite.valeur()), T0.plusSeconds(120));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitLireLesConsommationsDePlusieursSitesEnUneRequete() {
        // Arrange
        ecrire(site, farine, new Ligne(NatureMouvement.SORTIE_PRODUCTION, "-2", "2"), T0);
        ecrire(autreSite, sucre, new Ligne(NatureMouvement.PERTE, "-1", "2"), T0);
        mesures.clear();

        // Act
        valorisation.consommations(locataire, new ValorisationInventairePubliee.Fenetre(Set.of(site.valeur(), autreSite.valeur()), T0,
                T0.plusSeconds(120)));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    // --- Outils ---

    /** Mouvement à écrire : nature, quantité signée et coût unitaire. */
    private record Ligne(NatureMouvement nature, String quantite, String cout) {
    }

    private MouvementInventaire ecrire(SiteId lieu, DenreeId denree, Ligne ligne, Instant le) {
        MouvementInventaire mouvement = mouvement(UUID.randomUUID(), new Ecriture(locataire, lieu, InventaireFabrique.CHEF, le), denree,
                ligne);
        mouvements.ajouter(mouvement);
        return mouvement;
    }

    private MouvementInventaire mouvement(UUID id, Ecriture ecriture, DenreeId denree, Ligne ligne) {
        DemandeMouvement demande = new DemandeMouvement(denree, ligne.nature(), q(ligne.quantite()), kilo, Optional.of(q(ligne.cout())),
                DemandeMouvement.Justification.parOrigine(new OrigineMouvement(TypeOrigine.RECEPTION, UUID.randomUUID())));
        return new MouvementInventaire(new MouvementId(id), ecriture, demande,
                new Valorisation(q(ligne.cout()), q(ligne.quantite()).multiply(q(ligne.cout()))));
    }

    private void ecrireAvecOrigine(DenreeId denree, String quantite, OrigineMouvement origine) {
        DemandeMouvement demande = new DemandeMouvement(denree, NatureMouvement.AJUSTEMENT, q(quantite), kilo, Optional.empty(),
                DemandeMouvement.Justification.parOrigine(origine));
        mouvements.ajouter(new MouvementInventaire(new MouvementId(UUID.randomUUID()), new Ecriture(locataire, site,
                InventaireFabrique.CHEF, T0), demande, new Valorisation(q("1"), q(quantite))));
    }

    /** Lot créé au site, à l'instant donné ; sa quantité est la première imputation. */
    private record Creation(SiteId site, Instant le) {
    }

    private static Creation cree(SiteId lieu, Instant le) {
        return new Creation(lieu, le);
    }

    private Lot lot(Creation creation, DenreeId denree, CaracteristiquesLot caracteristiques, String quantite) {
        Lot lot = new Lot(LotsFabrique.lotId(), new Ecriture(locataire, creation.site(), InventaireFabrique.CHEF, creation.le()), denree,
                kilo, caracteristiques, Optional.empty(), Optional.empty());
        lots.ajouter(lot);
        imputer(lot, quantite);
        return lot;
    }

    private static CaracteristiquesLot numerote(String numero) {
        return new CaracteristiquesLot(Optional.empty(), Optional.of(numero), Optional.empty());
    }

    private void imputer(Lot lot, String quantite) {
        lots.imputer(new ImputationsLots(lot.creation(), List.of(new ImputationLot(lot.id(), q(quantite), RaisonImputation.CREATION,
                Optional.empty()))));
    }

    private PriseInventaire commencee(SiteId lieu, Instant le, List<DenreeId> aCompter) {
        return commencee(new PriseId(UUID.randomUUID()), lieu, le, aCompter);
    }

    private PriseInventaire commencee(PriseId id, SiteId lieu, Instant le, List<DenreeId> aCompter) {
        PriseInventaire prise = PriseInventaire.commencer(locataire, id, new PriseInventaire.Entete(lieu,
                new PeriodiciteId(UUID.randomUUID()), InventaireFabrique.CHEF, le), aCompter);
        prises.ajouter(prise);
        return prise;
    }

    private PriseInventaire terminee(SiteId lieu, Instant le, Map<DenreeId, String> comptes) {
        return terminee(new PriseId(UUID.randomUUID()), lieu, le, comptes);
    }

    private PriseInventaire terminee(PriseId id, SiteId lieu, Instant le, Map<DenreeId, String> comptes) {
        PriseInventaire prise = commencee(id, lieu, le, List.copyOf(comptes.keySet()));
        for (Map.Entry<DenreeId, String> compte : comptes.entrySet()) {
            prise = prise.compter(compte.getKey(), new Ecart(q(compte.getValue()), q("10")), SeuilEcart.PAR_DEFAUT,
                    compte(compte.getValue(), true, le));
            prises.enregistrerLigne(prise, compte.getKey());
        }
        PriseInventaire finie = prise.terminer(le.plusSeconds(60));
        prises.enregistrerTerminaison(finie);
        return finie;
    }

    private static Comptage compte(String quantite, boolean estConfirme, Instant le) {
        return new Comptage(q(quantite), estConfirme, new Acteur("compteur"), le);
    }

    private static BigDecimal q(String valeur) {
        return new BigDecimal(valeur);
    }
}
