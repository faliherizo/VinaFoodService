package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresContrats;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresListesPrix;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ListePrixLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixConvenusPublies;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixEnVigueur;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.PrixConvenuPublieVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.LignePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ContratRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.NumeroContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PeriodeContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SourcePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Tolerance;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Règles de choix des lectures publiées de la tarification (VF-66) : prix en vigueur (date la plus récente, puis dernier ajouté) et
 * prix convenus (contrat le plus récent qui dessert le site au jour, puis numéro), chacune en une requête.
 */
class LecturesTarificationPostgresTest extends IntegrationPostgres {

    private static final LocalDate JOUR = LocalDate.of(2026, 9, 15);

    @Autowired
    private PrixEnVigueur prixEnVigueur;

    @Autowired
    private PrixConvenusPublies convenus;

    @Autowired
    private ListePrixRepository listes;

    @Autowired
    private ContratRepository contrats;

    @Autowired
    private ContratLecture lectureContrats;

    @Autowired
    private ListePrixLecture lectureListes;

    @Autowired
    private EntityManagerFactory fabrique;

    private Statistics mesures;
    private final LocataireId locataire = TarificationFabrique.locataire();
    private final FournisseurId fournisseur = TarificationFabrique.fournisseur();
    private final SiteId site = TarificationFabrique.site();
    private final ArticleRetenu article = TarificationFabrique.article("DN-1");

    @BeforeEach
    void mesurerLesRequetes() {
        mesures = fabrique.unwrap(SessionFactory.class).getStatistics();
        mesures.setStatisticsEnabled(true);
    }

    @AfterEach
    void arreterLaMesure() {
        mesures.setStatisticsEnabled(false);
    }

    @Test
    void doitRendreLeDernierPrixAjouteAuMemeJourDEntreeEnVigueur() {
        // Arrange
        prixAuMemeJour();

        // Act
        Map<ArticleId, Montant> enVigueur = prixEnVigueur.prix(locataire, Set.of(article.article()), TarificationFabrique.AUJOURDHUI);

        // Assert
        assertThat(enVigueur.get(article.article()).valeur()).isEqualByComparingTo("12.25");
    }

    @Test
    void doitLireLesPrixEnVigueurEnUneRequete() {
        // Arrange
        prixAuMemeJour();
        mesures.clear();

        // Act
        prixEnVigueur.prix(locataire, Set.of(article.article()), TarificationFabrique.AUJOURDHUI);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    @Test
    void doitRendreLePrixDeLaDateLaPlusRecenteNonFuture() {
        // Arrange
        listes.ajouter(liste(TarificationFabrique.AUJOURDHUI.minusDays(10), "9.5"));
        listes.ajouter(liste(TarificationFabrique.AUJOURDHUI.minusDays(5), "10.75"));
        listes.ajouter(liste(TarificationFabrique.AUJOURDHUI.minusDays(20), "8"));

        // Act
        Map<ArticleId, Montant> enVigueur = prixEnVigueur.prix(locataire, Set.of(article.article(), new ArticleId(UUID.randomUUID())),
                TarificationFabrique.AUJOURDHUI);

        // Assert
        assertThat(enVigueur).containsOnlyKeys(article.article());
        assertThat(enVigueur.get(article.article()).valeur()).isEqualByComparingTo("10.75");
    }

    @Test
    void doitTaireLesPrixDUnAutreTenant() {
        // Arrange
        listes.ajouter(liste(TarificationFabrique.AUJOURDHUI.minusDays(5), "10.75"));

        // Act
        Map<ArticleId, Montant> enVigueur = prixEnVigueur.prix(TarificationFabrique.locataire(), Set.of(article.article()),
                TarificationFabrique.AUJOURDHUI);

        // Assert
        assertThat(enVigueur).isEmpty();
    }

    @Test
    void doitRetenirLeContratLePlusRecentPuisLePremierNumero() {
        // Arrange
        Contrat retenu = contratsConcurrents();

        // Act
        Map<UUID, PrixConvenuPublieVue> prix = convenus.prixConvenus(locataire, achat(JOUR),
                Set.of(article.article().valeur(), UUID.randomUUID()));

        // Assert
        assertThat(prix).containsOnlyKeys(article.article().valeur());
        PrixConvenuPublieVue vue = prix.get(article.article().valeur());
        assertThat(vue.contrat()).isEqualTo(retenu.entete().id().valeur());
        assertThat(vue.numeroContrat()).isEqualTo("A-RECENT");
        assertThat(vue.prix()).isEqualByComparingTo("12");
        assertThat(vue.tolerance()).isEqualByComparingTo("2.5");
    }

    @Test
    void doitLireLesPrixConvenusEnUneRequete() {
        // Arrange
        contratsConcurrents();
        mesures.clear();

        // Act
        convenus.prixConvenus(locataire, achat(JOUR), Set.of(article.article().valeur(), UUID.randomUUID()));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    static Stream<Arguments> joursDuContrat() {
        return Stream.of(Arguments.of(LocalDate.of(2025, 12, 31), true), Arguments.of(LocalDate.of(2026, 1, 1), false));
    }

    @ParameterizedTest
    @MethodSource("joursDuContrat")
    void doitRetenirUnContratJusquASonDernierJourSeulement(LocalDate jour, boolean retenu) {
        // Arrange
        convenir(contrat("ECHU", LocalDate.of(2025, 1, 1), site), "10");

        // Act
        Map<UUID, PrixConvenuPublieVue> prix = convenus.prixConvenus(locataire, achat(jour), Set.of(article.article().valeur()));

        // Assert
        assertThat(prix.containsKey(article.article().valeur())).isEqualTo(retenu);
    }

    @Test
    void doitIgnorerLesContratsDUnAutreFournisseur() {
        // Arrange
        convenir(contrat("EN-COURS", LocalDate.of(2025, 1, 1), site), "10");

        // Act
        Map<UUID, PrixConvenuPublieVue> prix = convenus.prixConvenus(locataire, new PrixConvenusPublies.Achat(UUID.randomUUID(),
                site.valeur(), LocalDate.of(2025, 6, 1)), Set.of(article.article().valeur()));

        // Assert
        assertThat(prix).isEmpty();
    }

    @Test
    void doitTaireLesContratsDUnAutreTenant() {
        // Arrange
        convenir(contrat("EN-COURS", LocalDate.of(2025, 1, 1), site), "10");

        // Act
        Map<UUID, PrixConvenuPublieVue> prix = convenus.prixConvenus(TarificationFabrique.locataire(), achat(LocalDate.of(2025, 6, 1)),
                Set.of(article.article().valeur()));

        // Assert
        assertThat(prix).isEmpty();
    }

    @Test
    void doitNeRendreAucunContratAUnPerimetreSansSite() {
        // Arrange
        convenir(contrat("EN-COURS", LocalDate.of(2025, 1, 1), site), "10");

        // Act
        Page<ContratVue> page = lectureContrats.contrats(locataire, new CriteresContrats(Optional.empty(), JOUR, Optional.of(Set.of())),
                new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).isEmpty();
    }

    @Test
    void doitNeRendreAucuneListeDePrixAUnPerimetreSansFournisseurSansInterrogerLaBase() {
        // Arrange
        listes.ajouter(liste(TarificationFabrique.AUJOURDHUI, "11"));
        mesures.clear();

        // Act
        Page<ListePrixVue> page = lectureListes.listes(locataire, new CriteresListesPrix(Optional.empty(), false, Optional.of(Set.of())),
                new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).isEmpty();
        assertThat(mesures.getPrepareStatementCount()).isZero();
    }

    /** Deux listes au même jour (11 puis 12,25), une plus ancienne et une future. */
    private void prixAuMemeJour() {
        listes.ajouter(liste(TarificationFabrique.AUJOURDHUI.minusDays(10), "9.5"));
        listes.ajouter(liste(TarificationFabrique.AUJOURDHUI, "11"));
        listes.ajouter(liste(TarificationFabrique.AUJOURDHUI, "12.25"));
        listes.ajouter(liste(TarificationFabrique.AUJOURDHUI.plusDays(1), "99"));
    }

    /** Contrats ancien, récents à même début (A-RECENT attendu), futur et d'un autre site ; rend le contrat attendu. */
    private Contrat contratsConcurrents() {
        convenir(contrat("B-ANCIEN", LocalDate.of(2026, 1, 1), site), "10");
        convenir(contrat("Z-RECENT", LocalDate.of(2026, 6, 1), site), "11");
        Contrat retenu = convenir(contrat("A-RECENT", LocalDate.of(2026, 6, 1), site), "12");
        convenir(contrat("C-FUTUR", JOUR.plusDays(1), site), "13");
        convenir(contrat("D-AUTRE-SITE", LocalDate.of(2026, 8, 1), TarificationFabrique.site()), "14");
        return retenu;
    }

    private PrixConvenusPublies.Achat achat(LocalDate jour) {
        return new PrixConvenusPublies.Achat(fournisseur.valeur(), site.valeur(), jour);
    }

    private Contrat contrat(String numero, LocalDate debut, SiteId dessert) {
        Contrat contrat = Contrat.creer(new Contrat.Entete(new ContratId(UUID.randomUUID()), locataire, fournisseur,
                new Contrat.Conditions(new NumeroContrat(numero), new PeriodeContrat(debut, debut.plusYears(1).minusDays(1)))),
                Set.of(dessert), TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT);
        contrats.ajouter(contrat);
        return contrat;
    }

    private Contrat convenir(Contrat contrat, String prix) {
        Contrat convenu = contrat.convenir(new Contrat.PrixConvenu(article, TarificationFabrique.montant(prix),
                new Tolerance(new BigDecimal("2.5"))), TarificationFabrique.surVersion(contrat));
        contrats.mettreAJour(convenu, contrat.revision().version());
        return convenu;
    }

    private ListePrix liste(LocalDate enVigueurLe, String prix) {
        ListePrix.Entete entete = new ListePrix.Entete(new ListePrixId(UUID.randomUUID()), locataire,
                new ListePrix.Provenance(fournisseur, enVigueurLe, SourcePrix.FICHIER),
                new ListePrix.Chargement(TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT));
        LignePrix ligne = LignePrix.controlee(1, new LignePrix.Saisie(article.codeProduit(), prix), new LignePrix.Controle(article,
                TarificationFabrique.montant(prix), Optional.empty(), Optional.empty()), SeuilVariation.PAR_DEFAUT);
        return ListePrix.charger(entete, List.of(ligne));
    }
}
