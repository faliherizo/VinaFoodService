package ca.vinaitsolution.vinafoodservice.retention.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.application.port.ArchiveLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.port.Archivage;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.ContenuArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DocumentArchiveVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Fonctions {@code retention.archiver} et {@code retention.disposer} (ADR 0031) sur PostgreSQL réel : séjours sortis et leurs mouvements
 * copiés dans l'archive puis retirés (CA-1), séjours en cours et récents gardés, autre tenant intact, archives échues détruites ;
 * lecture de l'archive paginée et filtrée.
 */
class ArchivageAdaptateurTest extends IntegrationPostgres {

    private static final Instant LIMITE = Instant.parse("2025-11-12T00:00:00Z");

    private final UUID locataire = UUID.randomUUID();
    private final UUID autre = UUID.randomUUID();

    @Autowired
    private Archivage archivage;

    @Autowired
    private ArchiveLecture archive;

    @Test
    void doitArchiverLesSejoursSortisAvantLaLimiteAvecLeursMouvements() {
        // Arrange
        UUID ancien = sejour(locataire, "2024-01-10 08:00", "2024-01-20 10:00");
        sejour(locataire, "2025-12-01 08:00", "2025-12-05 10:00");
        sejour(locataire, "2024-01-10 08:00", null);
        sejour(autre, "2024-01-10 08:00", "2024-01-20 10:00");

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "SEJOURS_CLOS", LIMITE, 1000);

        // Assert
        assertThat(archivees).isEqualTo(1);
        assertThat(compter("parcours.sejour", locataire)).isEqualTo(2);
        assertThat(compter("parcours.mouvement", locataire)).isEqualTo(2);
        assertThat(compter("parcours.sejour", autre)).isEqualTo(1);
        Page<DocumentArchiveVue> page = archive.lister(new LocataireId(locataire), Optional.of("SEJOURS_CLOS"), new Pagination(1, 20));
        assertThat(page.elements()).singleElement().satisfies(document -> {
            assertThat(document.sourceId()).isEqualTo(ancien);
            assertThat(document.famille()).isEqualTo("CLINIQUE");
        });
        assertThat(archive.contenu(new LocataireId(locataire), page.elements().getFirst().id().toString())).get()
                .extracting(ContenuArchiveVue::contenu).asString().contains("\"mouvements\"").contains("\"ADMISSION\"");
    }

    @Test
    void doitArchiverLesTracesTermineesEtNeRienMontrerAUnAutreTenant() {
        // Arrange
        consultation(locataire, "2024-01-10T10:00:00Z");

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "CONSULTATIONS_SENSIBLES", LIMITE, 1000);

        // Assert
        assertThat(archivees).isEqualTo(1);
        assertThat(archive.lister(new LocataireId(locataire), Optional.empty(), new Pagination(1, 20)).total()).isEqualTo(1);
        assertThat(archive.lister(new LocataireId(autre), Optional.empty(), new Pagination(1, 20)).total()).isZero();
        assertThat(archive.lister(new LocataireId(locataire), Optional.of("SEJOURS_CLOS"), new Pagination(1, 20)).total()).isZero();
    }

    @Test
    void doitArchiverEnFamilleAuditLesEntreesEchuesDuJournalDesAcces() {
        // Arrange
        acces(locataire, "2024-01-10T10:00:00Z");
        acces(locataire, "2026-01-10T10:00:00Z");

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "JOURNAL_ACCES", LIMITE, 1000);

        // Assert
        assertThat(archivees).isEqualTo(1);
        assertThat(compter("identite.journal_acces", locataire)).isEqualTo(1);
        assertThat(archive.lister(new LocataireId(locataire), Optional.of("JOURNAL_ACCES"), new Pagination(1, 20)).elements())
                .singleElement().satisfies(document -> assertThat(document.famille()).isEqualTo("AUDIT"));
        assertThat(archivage.disposer(new LocataireId(locataire), "JOURNAL_ACCES", Instant.now().plusSeconds(60), 1000)).isEqualTo(1);
    }

    /** retention:007 reprend les fonctions de retention:006 (VM-04b) : les deux catégories s'archivent après la dernière migration. */
    @Test
    void doitArchiverLaQuarantaineReserveeEtLeJournalDesAccesApresLaDerniereMigration() {
        // Arrange
        UUID reservee = message(locataire, connecteur(locataire), "RECU", "2024-01-11T10:00:00Z");
        acces(locataire, "2024-01-10T10:00:00Z");

        // Act
        int quarantaine = archivage.archiver(new LocataireId(locataire), "QUARANTAINE_MESSAGES", LIMITE, 1000);

        // Assert
        assertThat(quarantaine).isEqualTo(1);
        assertThat(archivage.archiver(new LocataireId(locataire), "JOURNAL_ACCES", LIMITE, 1000)).isEqualTo(1);
        assertThat(archive.lister(new LocataireId(locataire), Optional.empty(), new Pagination(1, 20)).elements())
                .extracting(DocumentArchiveVue::categorie, DocumentArchiveVue::famille)
                .containsExactlyInAnyOrder(tuple("QUARANTAINE_MESSAGES", "ADMINISTRATIVE"), tuple("JOURNAL_ACCES", "AUDIT"));
        assertThat(archive.lister(new LocataireId(locataire), Optional.of("QUARANTAINE_MESSAGES"), new Pagination(1, 20)).elements())
                .singleElement().extracting(DocumentArchiveVue::sourceId).isEqualTo(reservee);
    }

    @Test
    void doitDetruireLesArchivesEchuesDeLaCategorieSeulement() {
        // Arrange
        sejour(locataire, "2024-01-10 08:00", "2024-01-20 10:00");
        consultation(locataire, "2024-01-10T10:00:00Z");
        archivage.archiver(new LocataireId(locataire), "SEJOURS_CLOS", LIMITE, 1000);
        archivage.archiver(new LocataireId(locataire), "CONSULTATIONS_SENSIBLES", LIMITE, 1000);

        // Act
        int detruites = archivage.disposer(new LocataireId(locataire), "SEJOURS_CLOS", Instant.now().plusSeconds(60), 1000);

        // Assert
        assertThat(detruites).isEqualTo(1);
        assertThat(archive.lister(new LocataireId(locataire), Optional.empty(), new Pagination(1, 20)).elements())
                .singleElement().extracting(DocumentArchiveVue::categorie).isEqualTo("CONSULTATIONS_SENSIBLES");
    }

    @Test
    void doitArchiverLesMessagesEtLesNotificationsTermines() {
        // Arrange
        UUID connecteur = UUID.randomUUID();
        proprietaire().sql("INSERT INTO integration.connecteur (locataire_id, id, code, nom, systeme_source, installation_id, type_dossier, "
                + "actif) VALUES (?, ?, 'ADT', 'ADT', 'CLINIBASE', ?, 'DOSSIER', true)").params(locataire, connecteur, UUID.randomUUID()).update();
        proprietaire().sql("INSERT INTO integration.message (locataire_id, id, connecteur_id, controle, evenement, statut, recu_le) "
                + "VALUES (?, ?, ?, 'C-1', 'A01', 'TRAITE', '2024-01-10T10:00:00Z')").params(locataire, UUID.randomUUID(), connecteur).update();
        proprietaire().sql("INSERT INTO notification.notification (locataire_id, id, type, destinataire, statut, tentatives, preparee) "
                + "VALUES (?, ?, 'ALERTE_PORTEUR', 'x@exemple.ca', 'ENVOYEE', 1, '2024-01-10T10:00:00Z')").params(locataire, UUID.randomUUID()).update();

        // Act
        int messages = archivage.archiver(new LocataireId(locataire), "TRACES_MESSAGES", LIMITE, 1000);

        // Assert
        assertThat(messages).isEqualTo(1);
        assertThat(archivage.archiver(new LocataireId(locataire), "NOTIFICATIONS", LIMITE, 1000)).isEqualTo(1);
        assertThat(compter("integration.message", locataire)).isZero();
        assertThat(compter("notification.notification", locataire)).isZero();
    }

    @Test
    void doitArchiverLesTracesEnExceptionEtReserveesOrphelinesSansLeurContenuChiffre() {
        // Arrange
        UUID connecteur = connecteur(locataire);
        UUID exception = message(locataire, connecteur, "EXCEPTION", "2024-01-10T10:00:00Z");
        proprietaire().sql("INSERT INTO integration.quarantaine (locataire_id, message_id, contenu_chiffre, conserve_le) "
                + "VALUES (?, ?, 'v1:AAAA', now())").params(locataire, exception).update();
        UUID reservee = message(locataire, connecteur, "RECU", "2024-01-11T10:00:00Z");
        message(locataire, connecteur, "TRAITE", "2024-01-12T10:00:00Z");
        message(locataire, connecteur, "RECU", "2026-01-11T10:00:00Z");

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "QUARANTAINE_MESSAGES", LIMITE, 1000);

        // Assert
        assertThat(archivees).isEqualTo(2);
        assertThat(compter("integration.message", locataire)).isEqualTo(2);
        assertThat(compter("integration.quarantaine", locataire)).isZero();
        Page<DocumentArchiveVue> page = archive.lister(new LocataireId(locataire), Optional.of("QUARANTAINE_MESSAGES"),
                new Pagination(1, 20));
        assertThat(page.elements()).extracting(DocumentArchiveVue::sourceId).containsExactlyInAnyOrder(exception, reservee);
        assertThat(page.elements()).allSatisfy(document -> assertThat(archive.contenu(new LocataireId(locataire),
                document.id().toString())).get().extracting(ContenuArchiveVue::contenu).asString().doesNotContain("v1:AAAA"));
    }

    @Test
    void doitRefuserUneCategorieHorsListeBlanche() {
        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class)
                .isThrownBy(() -> archivage.archiver(new LocataireId(locataire), "PATIENTS", LIMITE, 1000));
    }

    @Test
    void doitRefuserDeDisposerDUneCategorieHorsListeBlanche() {
        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class)
                .isThrownBy(() -> archivage.disposer(new LocataireId(locataire), "PATIENTS", LIMITE, 1000));
    }

    @Test
    void doitRendreVideUnDocumentInconnu() {
        // Act
        Optional<ContenuArchiveVue> contenu = archive.contenu(new LocataireId(locataire), UUID.randomUUID().toString());

        // Assert
        assertThat(contenu).isEmpty();
    }

    private UUID sejour(UUID tenant, String admission, String sortie) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO parcours.sejour (locataire_id, id, patient_id, installation_id, numero_visite, admis_le, sorti_le) "
                + "VALUES (?, ?, ?, ?, ?, ?::timestamp, ?::timestamp)").params(tenant, id, UUID.randomUUID(), UUID.randomUUID(),
                "V-" + id.toString().substring(0, 8), admission, sortie).update();
        proprietaire().sql("INSERT INTO parcours.mouvement (locataire_id, sejour_id, rang, unite_id, debut, nature) "
                + "VALUES (?, ?, 1, ?, ?::timestamp, 'ADMISSION')").params(tenant, id, UUID.randomUUID(), admission).update();
        return id;
    }

    private void consultation(UUID tenant, String horodatage) {
        proprietaire().sql("INSERT INTO audit.consultation_sensible (locataire_id, id, acteur, nature, patient_id, element_id, horodatage) "
                + "VALUES (?, ?, 'archiviste', 'DEMASQUAGE_IDENTIFIANT', ?, ?, ?::timestamptz)").params(tenant, UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), horodatage).update();
    }

    private void acces(UUID tenant, String horodatage) {
        proprietaire().sql("INSERT INTO identite.journal_acces (locataire_id, id, horodatage, nature, sujet, methode, origine) "
                + "VALUES (:l, :id, CAST(:h AS timestamptz), 'CONNEXION', 'jtremblay', 'ANNUAIRE', '10.20.0.7')").param("l", tenant)
                .param("id", UUID.randomUUID()).param("h", horodatage).update();
    }

    private UUID connecteur(UUID tenant) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO integration.connecteur (locataire_id, id, code, nom, systeme_source, installation_id, type_dossier, "
                + "actif) VALUES (?, ?, ?, 'GespharX', 'GESPHARX', ?, 'DOSSIER', true)").params(tenant, id,
                "GX-" + id.toString().substring(0, 8), UUID.randomUUID()).update();
        return id;
    }

    private UUID message(UUID tenant, UUID connecteur, String statut, String recuLe) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO integration.message (locataire_id, id, connecteur_id, controle, evenement, statut, recu_le) "
                + "VALUES (?, ?, ?, ?, 'O17', ?, ?::timestamptz)").params(tenant, id, connecteur, "C-" + id.toString().substring(0, 8),
                statut, recuLe).update();
        return id;
    }

    private long compter(String table, UUID tenant) {
        return proprietaire().sql("SELECT count(*) FROM " + table + " WHERE locataire_id = ?").param(tenant).query(Long.class).single();
    }
}
