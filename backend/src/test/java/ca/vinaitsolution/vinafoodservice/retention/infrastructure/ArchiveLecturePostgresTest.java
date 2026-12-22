package ca.vinaitsolution.vinafoodservice.retention.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.application.port.ArchiveLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.ContenuArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DocumentArchiveVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lecture de l'archive contre PostgreSQL réel (VF-74), jouée avant et après la réécriture en HQL : valeurs, ordre et départage à
 * instant égal, pagination, filtre de catégorie, isolement, contenu tel que la base le texte. Le nombre de requêtes est celui
 * qu'Hibernate prépare : l'ancien accès par {@code JdbcClient} y échappait, le filet joué avant n'en bornait donc que le maximum ; il
 * est exact après la réécriture.
 */
class ArchiveLecturePostgresTest extends IntegrationPostgres {

    private static final Instant ARCHIVE = Instant.parse("2026-03-01T10:00:00Z");
    private static final Instant REFERENCE = Instant.parse("2025-01-20T08:30:00Z");
    private static final UUID PREMIER = UUID.fromString("10000000-0000-4000-8000-000000000000");
    private static final UUID SECOND = UUID.fromString("20000000-0000-4000-8000-000000000000");
    private static final String NOTIFICATIONS = "NOTIFICATIONS";

    private final UUID locataire = UUID.randomUUID();
    private final UUID autre = UUID.randomUUID();

    @Autowired
    private ArchiveLecture archive;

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
    void doitRendreLesChampsDuDocumentArchive() {
        // Arrange
        UUID source = UUID.randomUUID();
        UUID document = document(locataire, UUID.randomUUID(), new Doc("AUDIT", "JOURNAL_ACCES", source, ARCHIVE));

        // Act
        Page<DocumentArchiveVue> page = archive.lister(new LocataireId(locataire), Optional.empty(), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).containsExactly(new DocumentArchiveVue(document, "AUDIT", "JOURNAL_ACCES", source, REFERENCE, ARCHIVE));
    }

    @Test
    void doitListerDuPlusRecemmentArchiveAuPlusAncien() {
        // Arrange
        UUID ancien = document(locataire, UUID.randomUUID(), notification(ARCHIVE.minusSeconds(3600)));
        UUID recent = document(locataire, UUID.randomUUID(), notification(ARCHIVE));

        // Act
        Page<DocumentArchiveVue> page = archive.lister(new LocataireId(locataire), Optional.empty(), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(DocumentArchiveVue::id).containsExactly(recent, ancien);
    }

    @Test
    void doitTrancherParLIdentifiantDeuxDocumentsArchivesAuMemeInstant() {
        // Arrange
        document(locataire, SECOND, notification(ARCHIVE));
        document(locataire, PREMIER, notification(ARCHIVE));

        // Act
        Page<DocumentArchiveVue> page = archive.lister(new LocataireId(locataire), Optional.empty(), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(DocumentArchiveVue::id).containsExactly(PREMIER, SECOND);
    }

    @Test
    void doitPaginerParDecalageEtCompterToutLeTenant() {
        // Arrange
        document(locataire, UUID.randomUUID(), notification(ARCHIVE));
        UUID milieu = document(locataire, UUID.randomUUID(), notification(ARCHIVE.minusSeconds(60)));
        document(locataire, UUID.randomUUID(), notification(ARCHIVE.minusSeconds(120)));

        // Act
        Page<DocumentArchiveVue> page = archive.lister(new LocataireId(locataire), Optional.empty(), new Pagination(2, 1));

        // Assert
        assertThat(page).extracting(p -> p.elements().stream().map(DocumentArchiveVue::id).toList(), Page::total)
                .containsExactly(List.of(milieu), 3L);
    }

    @Test
    void doitFiltrerParCategorie() {
        // Arrange
        UUID notification = document(locataire, UUID.randomUUID(), notification(ARCHIVE));
        document(locataire, UUID.randomUUID(), new Doc("AUDIT", "JOURNAL_ACCES", UUID.randomUUID(), ARCHIVE));

        // Act
        Page<DocumentArchiveVue> page = archive.lister(new LocataireId(locataire), Optional.of(NOTIFICATIONS), new Pagination(1, 20));

        // Assert
        assertThat(page).extracting(p -> p.elements().stream().map(DocumentArchiveVue::id).toList(), Page::total)
                .containsExactly(List.of(notification), 1L);
    }

    @Test
    void doitNeRienListerDUnAutreTenant() {
        // Arrange
        document(autre, UUID.randomUUID(), notification(ARCHIVE));

        // Act
        Page<DocumentArchiveVue> page = archive.lister(new LocataireId(locataire), Optional.of(NOTIFICATIONS), new Pagination(1, 20));

        // Assert
        assertThat(page).extracting(p -> p.elements().size(), Page::total).containsExactly(0, 0L);
    }

    @Test
    void doitRendreLeContenuTelQueLaBaseLeTexte() {
        // Arrange
        UUID document = document(locataire, UUID.randomUUID(), notification(ARCHIVE));

        // Act
        Optional<ContenuArchiveVue> contenu = archive.contenu(new LocataireId(locataire), document.toString());

        // Assert
        assertThat(contenu).get().extracting(ContenuArchiveVue::contenu).isEqualTo(contenuTexte(document));
    }

    @Test
    void doitRendreLeDocumentAvecSonContenu() {
        // Arrange
        UUID source = UUID.randomUUID();
        UUID document = document(locataire, UUID.randomUUID(), new Doc("ADMINISTRATIVE", NOTIFICATIONS, source, ARCHIVE));

        // Act
        Optional<ContenuArchiveVue> contenu = archive.contenu(new LocataireId(locataire), document.toString());

        // Assert
        assertThat(contenu).get().extracting(ContenuArchiveVue::document)
                .isEqualTo(new DocumentArchiveVue(document, "ADMINISTRATIVE", NOTIFICATIONS, source, REFERENCE, ARCHIVE));
    }

    @Test
    void doitNePasRendreLeContenuDUnDocumentDUnAutreTenant() {
        // Arrange
        UUID etranger = document(autre, UUID.randomUUID(), notification(ARCHIVE));

        // Act
        Optional<ContenuArchiveVue> contenu = archive.contenu(new LocataireId(locataire), etranger.toString());

        // Assert
        assertThat(contenu).isEmpty();
    }

    @Test
    void doitLireUnePageDeLArchiveEnDeuxRequetes() {
        // Arrange
        document(locataire, UUID.randomUUID(), notification(ARCHIVE));
        document(locataire, UUID.randomUUID(), notification(ARCHIVE.minusSeconds(60)));
        mesures.clear();

        // Act
        archive.lister(new LocataireId(locataire), Optional.of(NOTIFICATIONS), new Pagination(1, 1));

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void doitLireUnContenuEnUneRequete() {
        // Arrange
        UUID document = document(locataire, UUID.randomUUID(), notification(ARCHIVE));
        mesures.clear();

        // Act
        archive.contenu(new LocataireId(locataire), document.toString());

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    /** Famille, catégorie, source et moment de l'archivage d'un document. */
    private record Doc(String famille, String categorie, UUID source, Instant archiveLe) {
    }

    private static Doc notification(Instant archiveLe) {
        return new Doc("ADMINISTRATIVE", NOTIFICATIONS, UUID.randomUUID(), archiveLe);
    }

    /** Contenu à clés désordonnées et espaces : la base le rend sous sa forme normalisée. */
    private static UUID document(UUID tenant, UUID id, Doc doc) {
        proprietaire().sql("INSERT INTO archive.document (locataire_id, id, famille, categorie, source_id, reference_le, archive_le, contenu) "
                + "VALUES (:l, :id, :f, :c, :s, :r, :a, CAST(:contenu AS jsonb))").param("l", tenant).param("id", id)
                .param("f", doc.famille()).param("c", doc.categorie()).param("s", doc.source())
                .param("r", Timestamp.from(REFERENCE)).param("a", Timestamp.from(doc.archiveLe()))
                .param("contenu", "{\"z\":  1, \"a\": {\"motif\": \"échu\", \"n\": [1, 2.50]}}").update();
        return id;
    }

    private static String contenuTexte(UUID document) {
        return proprietaire().sql("SELECT contenu::text FROM archive.document WHERE id = :id").param("id", document)
                .query(String.class).single();
    }
}
