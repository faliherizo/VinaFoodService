package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.referentiel.application.critere.CriteresLectureCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.CatalogueLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.TypeIdentifiantLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.TypeIdentifiantVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.TypeIdentifiantRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.TypesIdentifiantFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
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

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lectures des catalogues et des types d'identifiant en HQL (VF-66) : nombre de requêtes fixe quel que soit le nombre de lignes
 * (une par liste bornée, deux par page), filtre de date et vigueur au jour relus comme avant. Chaque essai éprouve un seul
 * comportement ; le nombre de requêtes a ses propres essais.
 */
class LecturesReferentielPostgresTest extends IntegrationPostgres {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 1);

    @Autowired
    private CatalogueRepository catalogues;

    @Autowired
    private ValeurCatalogueRepository valeurs;

    @Autowired
    private CorrespondanceRepository correspondances;

    @Autowired
    private TypeIdentifiantRepository types;

    @Autowired
    private CatalogueLecture lecture;

    @Autowired
    private TypeIdentifiantLecture lectureTypes;

    @Autowired
    private EntityManagerFactory fabrique;

    private Statistics mesures;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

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
    void doitLireUnePageDeValeursEtCalculerLaVigueurAuJour() {
        // Arrange
        Catalogue catalogue = valeursRetireesEtSuspendues("unites");

        // Act
        Page<ValeurCatalogueVue> page = lecture.valeurs(locataire, tous(catalogue), new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(5);
        assertThat(page.elements()).extracting(ValeurCatalogueVue::code).containsExactly("V0", "V1", "V2", "V3", "V4");
        assertThat(page.elements()).extracting(ValeurCatalogueVue::estEnVigueur).containsExactly(true, false, false, true, true);
        assertThat(page.elements().get(1).effetAu()).contains(AUJOURDHUI);
    }

    @Test
    void doitLireUnePageDeValeursEnDeuxRequetes() {
        // Arrange
        Catalogue catalogue = valeursRetireesEtSuspendues("unites");
        mesures.clear();

        // Act
        lecture.valeurs(locataire, tous(catalogue), new Pagination(1, 20));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    static Stream<Arguments> datesDeVigueur() {
        return Stream.of(Arguments.of(AUJOURDHUI.minusDays(1), List.of("ACTUEL", "ANCIEN")),
                Arguments.of(AUJOURDHUI, List.of("ACTUEL")),
                Arguments.of(CatalogueFabrique.DEBUT.minusDays(1), List.of()));
    }

    @ParameterizedTest
    @MethodSource("datesDeVigueur")
    void doitFiltrerLesValeursEnVigueurAUneDate(LocalDate date, List<String> attendues) {
        // Arrange
        Catalogue catalogue = catalogue("modes");
        ValeurCatalogue retiree = CatalogueFabrique.valeur(catalogue, "ANCIEN");
        valeurs.ajouter(retiree);
        retiree.retirer(AUJOURDHUI);
        valeurs.mettreAJour(retiree);
        valeurs.ajouter(CatalogueFabrique.valeur(catalogue, "ACTUEL"));

        // Act
        Page<ValeurCatalogueVue> page = lecture.valeurs(locataire, new CriteresLectureCatalogue(catalogue.id(), Optional.of(date),
                AUJOURDHUI), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(ValeurCatalogueVue::code).containsExactlyElementsOf(attendues);
        assertThat(page.total()).isEqualTo(attendues.size());
    }

    @Test
    void doitLireUnePageDeCorrespondancesAvecLeCodeDeLaValeur() {
        // Arrange
        Catalogue catalogue = correspondancesCroisees("allergenes");

        // Act
        Page<CorrespondanceVue> page = lecture.correspondances(locataire, tous(catalogue), new Pagination(1, 3));

        // Assert
        assertThat(page.total()).isEqualTo(4);
        assertThat(page.elements()).extracting(CorrespondanceVue::codeSource).containsExactly("S0", "S1", "S2");
        assertThat(page.elements()).extracting(CorrespondanceVue::codeValeur).containsExactly("C3", "C2", "C1");
        assertThat(page.elements()).allMatch(CorrespondanceVue::estEnVigueur);
    }

    @Test
    void doitLireUnePageDeCorrespondancesEnDeuxRequetes() {
        // Arrange
        Catalogue catalogue = correspondancesCroisees("allergenes");
        mesures.clear();

        // Act
        lecture.correspondances(locataire, tous(catalogue), new Pagination(1, 3));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitListerLesCataloguesParCode() {
        // Arrange
        catalogue("especes");
        catalogue("aliments");

        // Act
        List<CatalogueVue> tous = lecture.catalogues(locataire);

        // Assert
        assertThat(tous).extracting(CatalogueVue::code).containsExactly("aliments", "especes");
    }

    @Test
    void doitListerLesCataloguesEnUneRequete() {
        // Arrange
        catalogue("especes");
        catalogue("aliments");
        mesures.clear();

        // Act
        lecture.catalogues(locataire);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    @Test
    void doitLireUnCatalogueParSonIdentifiant() {
        // Arrange
        Catalogue catalogue = catalogue("especes");

        // Act
        Optional<CatalogueVue> lu = lecture.catalogue(locataire, catalogue.id());

        // Assert
        assertThat(lu).map(CatalogueVue::libelles).contains(catalogue.libelles().parLangue());
    }

    static Stream<Arguments> joursDeResolution() {
        return Stream.of(Arguments.of(AUJOURDHUI, Optional.of("POULET")), Arguments.of(CatalogueFabrique.DEBUT.minusDays(1),
                Optional.empty()));
    }

    @ParameterizedTest
    @MethodSource("joursDeResolution")
    void doitResoudreUnCodeSourceSeulementPendantLaVigueurDeSaCorrespondance(LocalDate jour, Optional<String> attendue) {
        // Arrange
        Catalogue catalogue = catalogue("especes");
        ValeurCatalogue cible = CatalogueFabrique.valeur(catalogue, "POULET");
        valeurs.ajouter(cible);
        Correspondance.Origine origine = CatalogueFabrique.origine("FOURN", "CHK");
        correspondances.ajouter(CatalogueFabrique.correspondance(cible, origine));

        // Act
        Optional<ValeurCatalogueVue> resolue = lecture.resoudre(locataire, new CodeCatalogue("especes"), origine, jour);

        // Assert
        assertThat(resolue.map(ValeurCatalogueVue::code)).isEqualTo(attendue);
    }

    @Test
    void doitDaterDeSaCreationUnCatalogueJamaisModifieDepuisLeSuiviDesVersions() {
        // Arrange
        Catalogue ancien = catalogue("anciens");
        proprietaire().sql("UPDATE referentiel.catalogue SET modifie_le = NULL, modifie_par = NULL WHERE locataire_id = :t AND id = :id")
                .param("t", locataire.valeur()).param("id", ancien.id().valeur()).update();
        Instant creeLe = proprietaire().sql("SELECT cree_le FROM referentiel.catalogue WHERE locataire_id = :t AND id = :id")
                .param("t", locataire.valeur()).param("id", ancien.id().valeur()).query(Timestamp.class).single()
                .toInstant();

        // Act
        Optional<Revision> revision = catalogues.charger(locataire, ancien.id()).map(Catalogue::revision);

        // Assert
        assertThat(revision).map(Revision::le).contains(creeLe);
        assertThat(revision).map(Revision::auteur).contains(Optional.empty());
    }

    @Test
    void doitDaterDeSaDerniereModificationUnCatalogueRenomme() {
        // Arrange
        Catalogue renomme = catalogue("renommes");
        catalogues.mettreAJour(renomme.renommer(CatalogueFabrique.libelles("Renommés"), CatalogueFabrique.modificationSur(renomme)),
                renomme.revision().version());

        // Act
        Optional<Catalogue> relu = catalogues.charger(locataire, renomme.id());

        // Assert
        assertThat(relu).map(Catalogue::revision).map(Revision::le).contains(CatalogueFabrique.MODIFIE_LE);
        assertThat(relu).map(Catalogue::libelles).contains(CatalogueFabrique.libelles("Renommés"));
    }

    @Test
    void doitListerLesTypesDIdentifiantParCode() {
        // Arrange
        deuxTypes();

        // Act
        List<TypeIdentifiantVue> liste = lectureTypes.lister(locataire, false);

        // Assert
        assertThat(liste).extracting(TypeIdentifiantVue::code).containsExactly("MATRICULE", "NAS");
    }

    @Test
    void doitListerLesTypesDIdentifiantEnUneRequete() {
        // Arrange
        deuxTypes();
        mesures.clear();

        // Act
        lectureTypes.lister(locataire, false);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    private Catalogue catalogue(String code) {
        Catalogue catalogue = CatalogueFabrique.catalogue(locataire, code);
        catalogues.ajouter(catalogue);
        return catalogue;
    }

    /** Cinq valeurs V0 à V4 : V1 retirée aujourd'hui, V2 suspendue. */
    private Catalogue valeursRetireesEtSuspendues(String code) {
        Catalogue catalogue = catalogue(code);
        List<ValeurCatalogue> ajoutees = IntStream.range(0, 5).mapToObj(rang -> CatalogueFabrique.valeur(catalogue, "V" + rang)).toList();
        ajoutees.forEach(valeurs::ajouter);
        ValeurCatalogue retiree = ajoutees.get(1);
        retiree.retirer(AUJOURDHUI);
        valeurs.mettreAJour(retiree);
        ValeurCatalogue suspendue = ajoutees.get(2);
        suspendue.suspendre();
        valeurs.mettreAJour(suspendue);
        return catalogue;
    }

    /** Quatre correspondances dont l'ordre des codes source est l'inverse de celui des valeurs : S0 → C3, …, S3 → C0. */
    private Catalogue correspondancesCroisees(String code) {
        Catalogue catalogue = catalogue(code);
        List<ValeurCatalogue> cibles = IntStream.range(0, 4).mapToObj(rang -> CatalogueFabrique.valeur(catalogue, "C" + rang)).toList();
        cibles.forEach(valeurs::ajouter);
        IntStream.range(0, 4).forEach(rang -> correspondances.ajouter(CatalogueFabrique.correspondance(cibles.get(rang),
                CatalogueFabrique.origine("FOURN", "S" + (3 - rang)))));
        return catalogue;
    }

    private void deuxTypes() {
        types.ajouter(TypesIdentifiantFabrique.type(locataire, TypesIdentifiantFabrique.nas()));
        types.ajouter(TypesIdentifiantFabrique.type(locataire, TypesIdentifiantFabrique.matricule()));
    }

    private static CriteresLectureCatalogue tous(Catalogue catalogue) {
        return new CriteresLectureCatalogue(catalogue.id(), Optional.empty(), AUJOURDHUI);
    }
}
