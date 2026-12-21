package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AccusesAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TraitementsAnomaliesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.AbonnementAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AbonnementsAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AccusesAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.TraitementsAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AccuseAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CibleAbonnement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NiveauCritique;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TraitementAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.AccuseAlerteJpa;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.TraitementAnomalieJpa;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lectures du pilotage que la réécriture en HQL pouvait changer (VF-70, ENF-12) : égalités d'instant, bornes de la période, natures
 * lues dans la clé d'une anomalie, et nombre de requêtes — constant quel que soit le nombre de sites, de clés ou d'abonnés.
 */
class LecturesPilotagePostgresTest extends IntegrationPostgres {

    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");
    private static final LocalDate JOUR = LocalDate.of(2026, 12, 3);
    private static final Acteur CHEF = new Acteur("chef");
    private static final UUID PETIT = new UUID(0, 1);
    private static final UUID GRAND = new UUID(0, 2);

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID site = UUID.randomUUID();

    @Autowired
    private AccusesAlertesRepository accuses;
    @Autowired
    private AccusesAlertesLecture etatsAlertes;
    @Autowired
    private TraitementsAnomaliesRepository traitements;
    @Autowired
    private TraitementsAnomaliesLecture etatsAnomalies;
    @Autowired
    private DonneesExclues exclusions;
    @Autowired
    private AvisAlertesRepository avis;
    @Autowired
    private AvisAlertesLecture avisLus;
    @Autowired
    private AbonnementsAlertesRepository abonnements;
    @Autowired
    private ParametresAlertesRepository parametres;
    @Autowired
    private TransactionTemplate transaction;
    @Autowired
    private EntityManager entites;
    @Autowired
    private PorteeLocataire portee;
    @Autowired
    private EntityManagerFactory fabrique;

    private Statistics mesures;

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
    void doitDepartagerDeuxAccusesDuMemeInstantParLePlusGrandIdentifiant() {
        // Arrange
        accuses.ajouter(locataire, new AccuseAlerte(GRAND, new AccuseAlerte.Cible("A", site), EtatAlerte.TRAITEE, Optional.of("Servi"),
                CHEF, LE));
        accuses.ajouter(locataire, new AccuseAlerte(PETIT, new AccuseAlerte.Cible("A", site), EtatAlerte.VUE, Optional.empty(), CHEF, LE));

        // Act
        Map<String, EtatAlerte> etats = etatsAlertes.etats(locataire, Set.of("A"));

        // Assert
        assertThat(etats).containsExactly(Map.entry("A", EtatAlerte.TRAITEE));
    }

    @Test
    void doitDepartagerDeuxTraitementsDuMemeInstantParLePlusGrandIdentifiant() {
        // Arrange
        String cle = cle("PRESENCE", site, JOUR);
        traiter(GRAND, cle, EtatAnomalie.EXCLUE);
        traiter(PETIT, cle, EtatAnomalie.JUSTIFIEE);

        // Act
        Map<String, EtatAnomalie> etats = etatsAnomalies.etats(locataire, Set.of(cle));

        // Assert
        assertThat(etats).containsExactly(Map.entry(cle, EtatAnomalie.EXCLUE));
        assertThat(exclues(Set.of(site))).hasSize(1);
    }

    @Test
    void doitInclureLesDeuxBornesDeLaPeriodeEtRienAuDela() {
        // Arrange
        List.of(JOUR.minusDays(2), JOUR.minusDays(1), JOUR, JOUR.plusDays(1), JOUR.plusDays(2))
                .forEach(jour -> traiter(UUID.randomUUID(), cle("PRODUCTION", site, jour), EtatAnomalie.EXCLUE));

        // Act
        List<DonneeExclueVue> exclues = exclues(Set.of(site));

        // Assert
        assertThat(exclues).extracting(DonneeExclueVue::jour).containsExactlyInAnyOrder(JOUR.minusDays(1), JOUR, JOUR.plusDays(1));
    }

    /** « PRESENCE » n'est une nature qu'au deuxième segment de la clé. */
    @Test
    void doitLireLaNatureAuDeuxiemeSegmentDeLaCleSeulement() {
        // Arrange
        traiter(UUID.randomUUID(), "ECART_HORS_NORME:PERTE:" + site + "|" + JOUR + "|" + UUID.randomUUID() + ":PRESENCE:x", EtatAnomalie.EXCLUE);
        traiter(UUID.randomUUID(), "PRESENCE:RECEPTION:" + site + "|" + JOUR + "|" + UUID.randomUUID(), EtatAnomalie.EXCLUE);
        traiter(UUID.randomUUID(), "ECART_HORS_NORME:PRESENCES:" + site + "|" + JOUR + "|" + UUID.randomUUID(), EtatAnomalie.EXCLUE);
        traiter(UUID.randomUUID(), "SANS_NATURE", EtatAnomalie.EXCLUE);

        // Act
        List<DonneeExclueVue> exclues = exclues(Set.of(site));

        // Assert
        assertThat(exclues).isEmpty();
    }

    @Test
    void doitLireLesExclusionsDeTousLesSitesEnUneRequete() {
        // Arrange
        Set<UUID> sites = IntStream.range(0, 22).mapToObj(rang -> UUID.randomUUID()).collect(Collectors.toSet());
        sites.forEach(un -> traiter(UUID.randomUUID(), un, cle("PRESENCE", un, JOUR), EtatAnomalie.EXCLUE));
        mesures.clear();

        // Act
        List<DonneeExclueVue> exclues = exclues(sites);

        // Assert
        assertThat(exclues).extracting(DonneeExclueVue::site).containsExactlyInAnyOrderElementsOf(sites);
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    @Test
    void doitLireLesEtatsDeToutesLesClesEnUneRequete() {
        // Arrange
        Set<String> cles = IntStream.range(0, 500).mapToObj(Integer::toString).collect(Collectors.toSet());
        accuses.ajouter(locataire, new AccuseAlerte(PETIT, new AccuseAlerte.Cible("7", site), EtatAlerte.VUE, Optional.empty(), CHEF, LE));
        mesures.clear();

        // Act
        Map<String, EtatAlerte> etats = etatsAlertes.etats(locataire, cles);

        // Assert
        assertThat(etats).containsOnlyKeys("7");
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    @Test
    void doitDepartagerDeuxAvisDuMemeInstantParLeurIdentifiantEnDeuxRequetes() {
        // Arrange
        avis.emettre(locataire, List.of(avis(GRAND, "A"), avis(PETIT, "B")));
        mesures.clear();

        // Act
        Page<AvisAlerte> page = avisLus.avis(locataire, "chef", new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(AvisAlerte::id).containsExactly(PETIT, GRAND);
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitLireTousLesAbonnementsEnUneRequete() {
        // Arrange
        CibleAbonnement partout = new CibleAbonnement(Optional.empty(), TypeAlerte.SURPLUS);
        CibleAbonnement auSite = new CibleAbonnement(Optional.of(site), TypeAlerte.SURPLUS);
        List.of("b", "a", "c").forEach(sujet -> abonnements.remplacer(new AbonnementAlertes(locataire,
                Abonne.utilisateur(new Acteur(sujet)), List.of(auSite, partout)), CHEF, LE));
        mesures.clear();

        // Act
        List<AbonnementAlertes> tous = abonnements.tous(locataire);

        // Assert
        assertThat(tous).extracting(abonnement -> abonnement.abonne().reference()).containsExactly("a", "b", "c");
        assertThat(tous).allSatisfy(abonnement -> assertThat(abonnement.cibles()).containsExactlyInAnyOrder(partout, auSite));
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    /** Lire, remplacer puis relire dans une même transaction : les lignes déjà lues ne gênent ni l'écriture ni la relecture. */
    @Test
    void doitRemplacerLesParametresLusDansLaMemeTransaction() {
        // Arrange
        UUID denree = UUID.randomUUID();
        configurer(denree, 15);

        // Act
        transaction.executeWithoutResult(statut -> configurer(denree, 20));

        // Assert
        ParametresAlertes relus = parametres.charger(locataire).orElseThrow();
        assertThat(relus.revision().version()).isEqualTo(new VersionAgregat(2));
        assertThat(relus.reglage(TypeAlerte.ECART)).isEqualTo(new ReglageAlerte(TypeAlerte.ECART, false, 20));
        assertThat(relus.niveaux()).hasSize(2);
    }

    /** Tables en ajout seul, lues par projection : seule une recherche par clé montre une colonne de clé mal désignée. */
    @Test
    void doitTrouverUneDecisionParSaCleDansSonTenantSeulement() {
        // Arrange
        UUID tenant = locataire.valeur();
        accuses.ajouter(locataire, new AccuseAlerte(PETIT, new AccuseAlerte.Cible("A", site), EtatAlerte.VUE, Optional.empty(), CHEF, LE));
        traiter(GRAND, "A", EtatAnomalie.JUSTIFIEE);

        // Act
        boolean trouvees = existe(locataire, AccuseAlerteJpa.class, new AccuseAlerteJpa.Cle(tenant, PETIT))
                && existe(locataire, TraitementAnomalieJpa.class, new TraitementAnomalieJpa.Cle(tenant, GRAND));

        // Assert
        assertThat(trouvees).isTrue();
        LocataireId autre = new LocataireId(UUID.randomUUID());
        assertThat(existe(autre, AccuseAlerteJpa.class, new AccuseAlerteJpa.Cle(tenant, PETIT))).isFalse();
        assertThat(existe(autre, TraitementAnomalieJpa.class, new TraitementAnomalieJpa.Cle(tenant, GRAND))).isFalse();
    }

    private boolean existe(LocataireId lecteur, Class<?> type, Object cle) {
        return transaction.execute(statut -> {
            portee.appliquer(lecteur);
            return entites.find(type, cle) != null;
        });
    }

    private void configurer(UUID denree, int seuil) {
        ParametresAlertes lus = parametres.charger(locataire).orElseGet(() -> ParametresAlertes.parDefaut(locataire));
        VersionAgregat lue = lus.revision().version();
        lus.remplacer(ParametresAlertes.Configuration.saisie(List.of(new ReglageAlerte(TypeAlerte.ECART, false, seuil)),
                List.of(new NiveauCritique(denree, Optional.empty(), BigDecimal.TEN),
                        new NiveauCritique(denree, Optional.of(site), BigDecimal.ONE))), new Modification(lue, CHEF, LE));
        parametres.enregistrer(lus, lue);
    }

    private List<DonneeExclueVue> exclues(Set<UUID> sites) {
        return exclusions.exclues(locataire, new DonneesExclues.Demande(sites, JOUR.minusDays(1), JOUR.plusDays(1)));
    }

    private void traiter(UUID id, String cle, EtatAnomalie decision) {
        traiter(id, site, cle, decision);
    }

    private void traiter(UUID id, UUID duSite, String cle, EtatAnomalie decision) {
        traitements.ajouter(locataire, new TraitementAnomalie(id, new TraitementAnomalie.Cible(cle, duSite), decision,
                Optional.of("Saisie erronée"), CHEF, LE));
    }

    private static String cle(String nature, UUID site, LocalDate jour) {
        return "SAISIE_INCOHERENTE:" + nature + ":" + site + "|" + jour + "|" + UUID.randomUUID() + ":2026-12-05T15:00:00Z";
    }

    private AvisAlerte avis(UUID id, String cle) {
        return new AvisAlerte(id, "chef", new AvisAlerte.Objet(cle, TypeAlerte.SURPLUS, site), LE, Optional.empty());
    }
}
