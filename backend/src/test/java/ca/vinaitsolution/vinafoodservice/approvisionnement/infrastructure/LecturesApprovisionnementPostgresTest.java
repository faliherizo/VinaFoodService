package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere.CriteresCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.AchatsPublies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ArticlesRecusPublies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandesPubliees;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.QuantitesEnAttente;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsPubliees;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.AchatPublieVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ArticleRecuPublieVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeRecuePublieeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandesSitePublieesVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AvancementReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.BonLivraison;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatSaisi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ProduitSubstitue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionFabrique;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CommandesAttendues;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeAttendueVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeRechercheeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneCommandeeVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lectures de l'approvisionnement contre PostgreSQL réel (VF-71) : valeurs agrégées (dernier constat, sommes, décomptes), tris et nombre
 * de requêtes des listes, joués avant et après la réécriture en HQL.
 */
class LecturesApprovisionnementPostgresTest extends IntegrationPostgres {

    private static final LocalDate LUNDI = CommandeFabrique.LUNDI;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId site = new SiteId(UUID.randomUUID());
    private final FournisseurId fournisseur = new FournisseurId(UUID.randomUUID());
    private final CommandeFabrique fabrique = new CommandeFabrique();

    @Autowired
    private CommandeRepository commandes;
    @Autowired
    private ReceptionRepository receptions;
    @Autowired
    private CommandeLecture lectureCommandes;
    @Autowired
    private ReceptionLecture lectureReceptions;
    @Autowired
    private QuantitesEnAttente enAttente;
    @Autowired
    private AchatsPublies achats;
    @Autowired
    private ArticlesRecusPublies articlesRecus;
    @Autowired
    private CommandesPubliees commandesPubliees;
    @Autowired
    private ReceptionsPubliees receptionsPubliees;
    @Autowired
    private ReceptionsHorsLigne horsLigne;
    @Autowired
    private CommandesAttendues attendues;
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
    void doitLireUnePageDeCommandesLeursBilansEtLeursLivraisonsEnQuatreRequetes() {
        // Arrange
        CommandeFournisseur premiere = ajoutee();
        CommandeFournisseur seconde = ajoutee();
        mesures.clear();

        // Act
        Page<CommandeVue> page = lectureCommandes.commandes(locataire, new CriteresCommandes(CriteresCommandes.Filtres.AUCUN,
                Optional.of(Set.of(site)), Optional.empty()), new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(CommandeVue::id).containsExactlyInAnyOrder(premiere.id().valeur(), seconde.id().valeur());
        assertThat(page.elements()).allSatisfy(vue -> {
            assertThat(vue.bilan().lignes()).isEqualTo(2);
            assertThat(vue.bilan().montant()).isEqualByComparingTo("110.90").hasScaleOf(2);
        });
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(4);
    }

    @Test
    void doitLireLesQuantitesEnAttenteDesSeulesCommandesNonSoldeesEnDeuxRequetes() {
        // Arrange
        envoyee();
        attestee(envoyee());
        mesures.clear();

        // Act
        Map<DenreeId, BigDecimal> attendues = enAttente.enAttente(locataire, site, Set.of(CommandeFabrique.POULET, CommandeFabrique.LAIT),
                new QuantitesEnAttente.Echeance(LUNDI.minusDays(1), new PeriodeBesoins(LUNDI, LUNDI.plusDays(2))));

        // Assert
        assertThat(attendues).hasSize(2);
        assertThat(attendues.get(CommandeFabrique.POULET)).isEqualByComparingTo("18");
        assertThat(attendues.get(CommandeFabrique.LAIT)).isEqualByComparingTo("16");
        assertThat(mesures.getPrepareStatementCount()).as("quantités livrées, puis lignes").isEqualTo(2);
    }

    @Test
    void doitLireLesEtatsDesReceptionsDUnePageEnUneRequete() {
        // Arrange
        CommandeId recue = attestee(envoyee()).entete().origine().commande();
        CommandeId sansReception = envoyee().id();
        mesures.clear();

        // Act
        Map<CommandeId, AvancementReception> etats = lectureReceptions.etats(locataire, Set.of(recue, sansReception));

        // Assert
        assertThat(etats).containsExactly(Map.entry(recue, AvancementReception.ATTESTEE));
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    @Test
    void doitLireLeDernierConstatDeChaqueArticleDansLaReception() {
        // Arrange
        Reception reception = attestee(envoyee());
        mesures.clear();

        // Act
        ReceptionVue vue = lectureReceptions.reception(locataire, reception.entete().origine().commande()).orElseThrow();

        // Assert
        assertThat(mesures.getPrepareStatementCount()).as("en-tête, derniers constats, photos, demande, retours").isEqualTo(5);
        assertThat(vue.constats()).extracting(ConstatSaisi::denree).containsExactly(CommandeFabrique.POULET, CommandeFabrique.LAIT);
        assertThat(vue.constats().getFirst().constat().retournee()).isEqualByComparingTo("0.5");
        assertThat(vue.remboursement()).isPresent();
    }

    @Test
    void doitAgregerLesAchatsAuDernierConstatEtAuPrixRecu() {
        // Arrange
        attestee(envoyee());
        attestee(envoyee());
        mesures.clear();

        // Act
        List<AchatPublieVue> lus = achats.achats(locataire, new AchatsPublies.Demande(Set.of(site.valeur()), LUNDI, LUNDI));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isOne();
        assertThat(lus).extracting(AchatPublieVue::denree).containsExactly(CommandeFabrique.POULET.valeur(), CommandeFabrique.LAIT.valeur());
        assertThat(lus.get(0).montant()).isEqualByComparingTo("89.50");
        assertThat(lus.get(0).nomDenree()).isEqualTo("Poitrine de poulet");
        assertThat(lus.get(1).montant()).isEqualByComparingTo("49.00");
    }

    @Test
    void doitNeRienAcheterSurUnePeriodeInversee() {
        // Arrange
        attestee(envoyee());

        // Act
        List<AchatPublieVue> lus = achats.achats(locataire, new AchatsPublies.Demande(Set.of(site.valeur()), LUNDI.plusDays(1), LUNDI));

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    void doitNeRienAcheterSansSite() {
        // Arrange
        attestee(envoyee());

        // Act
        List<AchatPublieVue> lus = achats.achats(locataire, new AchatsPublies.Demande(Set.of(), LUNDI, LUNDI));

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    void doitPublierLesArticlesRecusAvecLaSommeDesConstatsEtLaSubstitution() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        attestee(commande);
        mesures.clear();

        // Act
        Map<UUID, List<ArticleRecuPublieVue>> lus = articlesRecus.articles(locataire,
                new ArticlesRecusPublies.Demande(Set.of(site.valeur(), UUID.randomUUID()), LUNDI, LUNDI));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isOne();
        assertThat(lus).containsOnlyKeys(site.valeur());
        List<ArticleRecuPublieVue> articles = lus.get(site.valeur());
        assertThat(articles).extracting(article -> article.denree().id())
                .containsExactly(CommandeFabrique.POULET.valeur(), CommandeFabrique.LAIT.valeur());
        ArticleRecuPublieVue poulet = articles.get(0);
        assertThat(poulet.commande().numero()).isEqualTo(commande.entete().numero().valeur());
        assertThat(poulet.quantites().livree()).isEqualByComparingTo("2");
        assertThat(poulet.prix().estSubstitue()).isFalse();
        assertThat(poulet.prix().recu()).isEmpty();
        ArticleRecuPublieVue lait = articles.get(1);
        assertThat(lait.prix().estSubstitue()).isTrue();
        assertThat(lait.prix().recu()).hasValueSatisfying(prix -> assertThat(prix).isEqualByComparingTo("24.5"));
    }

    @Test
    void doitNeLireAucunArticleRecuSansSite() {
        // Arrange
        attestee(envoyee());

        // Act
        Map<UUID, List<ArticleRecuPublieVue>> lus = articlesRecus.articles(locataire, new ArticlesRecusPublies.Demande(Set.of(), LUNDI, LUNDI));

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    void doitDecompterLesCommandesParSiteEnUneRequete() {
        // Arrange
        aValiderEnvoyeeEtBrouillon();
        mesures.clear();

        // Act
        List<CommandesSitePublieesVue> decomptes = commandesPubliees.decomptes(locataire, Set.of(site.valeur(), UUID.randomUUID()), LUNDI);

        // Assert
        assertThat(decomptes).containsExactly(new CommandesSitePublieesVue(site.valeur(), 1, 1));
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    @Test
    void doitNePlusCompterUneCommandeEnvoyeeDontLaLivraisonEstPassee() {
        // Arrange
        aValiderEnvoyeeEtBrouillon();

        // Act
        List<CommandesSitePublieesVue> decomptes = commandesPubliees.decomptes(locataire, Set.of(site.valeur()), LUNDI.plusDays(1));

        // Assert
        assertThat(decomptes).containsExactly(new CommandesSitePublieesVue(site.valeur(), 1, 0));
    }

    @Test
    void doitPublierLesReceptionsEnDeuxRequetes() {
        // Arrange
        CommandeFournisseur recue = envoyee();
        attestee(recue);
        CommandeFournisseur enCours = envoyee();
        receptions.ajouter(new ReceptionFabrique().commencer(enCours));
        CommandeFournisseur sansReception = envoyee();
        CommandeFournisseur brouillon = ajoutee();
        mesures.clear();

        // Act
        List<CommandeRecuePublieeVue> lues = receptionsPubliees.commandes(locataire, Set.of(recue.id().valeur(), enCours.id().valeur(),
                sansReception.id().valeur(), brouillon.id().valeur()));

        // Assert
        assertThat(lues).extracting(CommandeRecuePublieeVue::id).containsExactlyInAnyOrder(recue.id().valeur(), enCours.id().valeur(),
                sansReception.id().valeur());
        CommandeRecuePublieeVue attestee = lues.stream().filter(vue -> vue.id().equals(recue.id().valeur())).findFirst().orElseThrow();
        assertThat(attestee.livraison()).hasValue(new CommandeRecuePublieeVue.Livraison(ReceptionFabrique.LIVRAISON, true));
        assertThat(attestee.articles()).extracting(CommandeRecuePublieeVue.Article::nom).containsExactly("Lait 2 %", "Poitrine de poulet");
        assertThat(attestee.articles().get(0).gardee()).hasValueSatisfying(gardee -> assertThat(gardee).isEqualByComparingTo("1"));
        assertThat(attestee.articles().get(1).gardee()).hasValueSatisfying(gardee -> assertThat(gardee).isEqualByComparingTo("0.5"));
        assertThat(lues).filteredOn(vue -> vue.id().equals(enCours.id().valeur())).singleElement().satisfies(vue -> {
            assertThat(vue.livraison()).hasValue(new CommandeRecuePublieeVue.Livraison(ReceptionFabrique.LIVRAISON, false));
            assertThat(vue.articles()).allSatisfy(article -> assertThat(article.gardee()).isEmpty());
        });
        assertThat(lues).filteredOn(vue -> vue.id().equals(sansReception.id().valeur())).singleElement()
                .satisfies(vue -> assertThat(vue.livraison()).isEmpty());
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitCumulerLeGardeDesLivraisonsAttesteesDUneCommande() {
        // Arrange
        // lait livré à moitié, reliquat attendu, puis reçu par une réception suivante.
        CommandeFournisseur commande = envoyee();
        Reception premiere = new ReceptionFabrique().commencer(commande);
        receptions.ajouter(premiere);
        premiere.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        premiere.constater(CommandeFabrique.LAIT, ReceptionFabrique.conforme("0.5"), ReceptionFabrique.par(1));
        premiere.attester(ReceptionFabrique.par(2), true);
        receptions.enregistrer(premiere, VersionAgregat.INITIALE);
        Reception suivante = Reception.commencerSuivante(new ReceptionId(UUID.randomUUID()), premiere,
                new Reception.Bon(new BonLivraison("BL-2"), ReceptionFabrique.LIVRAISON.plusDays(2)),
                new Acte(CommandeFabrique.CHEF, ReceptionFabrique.RECUE));
        receptions.ajouter(suivante);
        suivante.constater(CommandeFabrique.LAIT, ReceptionFabrique.conforme("0.5"), ReceptionFabrique.par(0));
        suivante.attester(ReceptionFabrique.par(1));
        receptions.enregistrer(suivante, VersionAgregat.INITIALE);

        // Act
        List<CommandeRecuePublieeVue> lues = receptionsPubliees.commandes(locataire, Set.of(commande.id().valeur()));

        // Assert
        assertThat(lues).singleElement().satisfies(vue -> {
            assertThat(vue.livraison()).hasValue(new CommandeRecuePublieeVue.Livraison(ReceptionFabrique.LIVRAISON.plusDays(2), true));
            assertThat(vue.articles()).extracting(CommandeRecuePublieeVue.Article::nom).containsExactly("Lait 2 %", "Poitrine de poulet");
            assertThat(vue.articles().get(0).gardee()).hasValueSatisfying(gardee -> assertThat(gardee).isEqualByComparingTo("1"));
            assertThat(vue.articles().get(1).gardee()).hasValueSatisfying(gardee -> assertThat(gardee).isEqualByComparingTo("1"));
        });
    }

    @Test
    void doitImputerLAchatDUnSubstitutASaPropreDenree() {
        // Arrange
        ProduitSubstitue substitut = new ProduitSubstitue(new DenreeId(UUID.randomUUID()), "Lait 3,25 %", new UniteId(UUID.randomUUID()),
                new ArticleId(UUID.randomUUID()), new Conditionnement("N-12", "Caisse de 12", new BigDecimal("12")),
                new BigDecimal("19.20"));
        Reception reception = new ReceptionFabrique().commencer(envoyee());
        receptions.ajouter(reception);
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(CommandeFabrique.LAIT, new ConstatArticle(new QuantiteRecue(BigDecimal.ONE), Optional.empty(),
                Optional.of(new Substitution(null, Optional.empty(), true, Optional.of(substitut))), Optional.empty(), Optional.empty(),
                Optional.empty()), ReceptionFabrique.par(1));
        reception.attester(ReceptionFabrique.par(2));
        receptions.enregistrer(reception, VersionAgregat.INITIALE);

        // Act
        List<AchatPublieVue> lus = achats.achats(locataire, new AchatsPublies.Demande(Set.of(site.valeur()), LUNDI, LUNDI));

        // Assert
        assertThat(lus).extracting(AchatPublieVue::denree).containsExactlyInAnyOrder(CommandeFabrique.POULET.valeur(),
                substitut.denree().valeur());
        assertThat(lus).filteredOn(achat -> achat.denree().equals(substitut.denree().valeur())).singleElement().satisfies(achat -> {
            assertThat(achat.nomDenree()).isEqualTo("Lait 3,25 %");
            assertThat(achat.montant()).isEqualByComparingTo("19.20");
        });
    }

    @Test
    void doitLireLaCommandeEnvoyeeParSonNumeroAvecLaQuantiteGardee() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        Reception reception = new ReceptionFabrique().commencer(commande);
        receptions.ajouter(reception);
        reception.constater(CommandeFabrique.LAIT, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.nonConforme("1", "1"), ReceptionFabrique.par(1));
        reception.attester(ReceptionFabrique.par(2));
        receptions.enregistrer(reception, VersionAgregat.INITIALE);

        // Act
        CommandeRecuePublieeVue lue = receptionsPubliees.commande(locataire, commande.entete().numero().valeur()).orElseThrow();

        // Assert
        assertThat(lue.articles()).extracting(article -> article.gardee().orElseThrow())
                .usingElementComparator(BigDecimal::compareTo).containsExactly(BigDecimal.ONE, BigDecimal.ZERO);
    }

    @Test
    void doitTelechargerLesReceptionsEnCoursAvecLeDernierConstat() {
        // Arrange
        CommandeFournisseur commande = envoyee();
        Reception reception = new ReceptionFabrique().commencer(commande);
        receptions.ajouter(reception);
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme("2"), ReceptionFabrique.par(0));
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(1));
        receptions.enregistrer(reception, VersionAgregat.INITIALE);
        attestee(envoyee());
        mesures.clear();

        // Act
        List<ReceptionHorsLigneVue> lues = horsLigne.enCours(locataire, site.valeur().toString());

        // Assert
        assertThat(mesures.getPrepareStatementCount()).as("réceptions, articles, avis de la seule commande").isEqualTo(3);
        assertThat(lues).singleElement().satisfies(vue -> {
            assertThat(vue.commandeId()).isEqualTo(commande.id().valeur());
            assertThat(vue.version()).isEqualTo(2);
            assertThat(vue.bon()).isEqualTo(new ReceptionHorsLigneVue.Bon("BL-1", ReceptionFabrique.LIVRAISON));
            assertThat(vue.articles()).extracting(ReceptionHorsLigneVue.ArticleHorsLigne::denreeNom)
                    .containsExactly("Lait 2 %", "Poitrine de poulet");
            assertThat(vue.articles().get(0).livree()).isEmpty();
            assertThat(vue.articles().get(1).livree()).hasValueSatisfying(livree -> assertThat(livree).isEqualByComparingTo("1"));
        });
    }

    @Test
    void doitNeTelechargerAucuneReceptionPourUnSiteMalForme() {
        // Arrange
        receptions.ajouter(new ReceptionFabrique().commencer(envoyee()));

        // Act
        List<ReceptionHorsLigneVue> lues = horsLigne.enCours(locataire, "pas-un-uuid");

        // Assert
        assertThat(lues).isEmpty();
    }

    @Test
    void doitNeTelechargerAucuneReceptionPourUnSiteSansReceptionEnCours() {
        // Arrange
        receptions.ajouter(new ReceptionFabrique().commencer(envoyee()));

        // Act
        List<ReceptionHorsLigneVue> lues = horsLigne.enCours(locataire, UUID.randomUUID().toString());

        // Assert
        assertThat(lues).isEmpty();
    }

    @Test
    void doitTrouverLaCommandeEnvoyeeAttendueParLeFournisseur() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act
        CommandeAttendueVue attendue = attendues.commande(locataire,
                new CommandeRechercheeVue(fournisseur.valeur(), commande.entete().numero().valeur())).orElseThrow();

        // Assert
        assertThat(attendue.id()).isEqualTo(commande.id().valeur());
        assertThat(attendue.site()).isEqualTo(site.valeur());
        assertThat(attendue.lignes()).extracting(LigneCommandeeVue::denree).containsExactly("Lait 2 %", "Poitrine de poulet");
        assertThat(attendue.lignes()).extracting(LigneCommandeeVue::codeProduit).containsExactly("N-16", "N-18");
    }

    @Test
    void doitNeJamaisAttendreUnBrouillon() {
        // Arrange
        CommandeFournisseur brouillon = ajoutee();

        // Act
        Optional<CommandeAttendueVue> attendue = attendues.commande(locataire,
                new CommandeRechercheeVue(fournisseur.valeur(), brouillon.entete().numero().valeur()));

        // Assert
        assertThat(attendue).isEmpty();
    }

    @Test
    void doitNeJamaisAttendreLaCommandeDUnAutreFournisseur() {
        // Arrange
        CommandeFournisseur commande = envoyee();

        // Act
        Optional<CommandeAttendueVue> attendue = attendues.commande(locataire,
                new CommandeRechercheeVue(UUID.randomUUID(), commande.entete().numero().valeur()));

        // Assert
        assertThat(attendue).isEmpty();
    }

    /** Au site : une commande soumise à la validation, une envoyée (livrée lundi), un brouillon. */
    private void aValiderEnvoyeeEtBrouillon() {
        CommandeFournisseur aValider = ajoutee();
        aValider.soumettre(new Modification(VersionAgregat.INITIALE, CommandeFabrique.CHEF, ReceptionFabrique.ENVOYEE));
        commandes.enregistrer(aValider, VersionAgregat.INITIALE);
        envoyee();
        ajoutee();
    }

    private CommandeFournisseur ajoutee() {
        CommandeFournisseur commande = fabrique.commande(locataire, site, fournisseur, CommandeFabrique.PREPAREE);
        commandes.ajouter(commande);
        return commande;
    }

    private CommandeFournisseur envoyee() {
        CommandeFournisseur commande = ajoutee();
        commande.soumettre(new Modification(VersionAgregat.INITIALE, CommandeFabrique.CHEF, ReceptionFabrique.ENVOYEE));
        commandes.enregistrer(commande, VersionAgregat.INITIALE);
        commande.valider(new Modification(new VersionAgregat(1), CommandeFabrique.CONSEILLER, ReceptionFabrique.ENVOYEE));
        commandes.enregistrer(commande, new VersionAgregat(1));
        return commande;
    }

    /** Poulet : 1 puis 1 dont 0,5 retourné ; lait : 1 substitué à 24,50 $ ; puis attestée. */
    private Reception attestee(CommandeFournisseur commande) {
        Reception reception = new ReceptionFabrique().commencer(commande);
        receptions.ajouter(reception);
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.nonConforme("1", "0.5"), ReceptionFabrique.par(1));
        reception.constater(CommandeFabrique.LAIT, ReceptionFabrique.substitue("1", "24.5"), ReceptionFabrique.par(2));
        reception.attester(ReceptionFabrique.par(3));
        receptions.enregistrer(reception, VersionAgregat.INITIALE);
        return reception;
    }
}
