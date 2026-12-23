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
 * Fonctions {@code retention.archiver} et {@code retention.disposer} (ADR 0031, ADR 0105) sur PostgreSQL réel : événements de sécurité
 * clos copiés dans l'archive puis retirés, événements ouverts et récents gardés, autre tenant intact, archives échues détruites ;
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
    void doitArchiverLesEvenementsDeSecuriteClosAvantLaLimite() {
        // Arrange
        UUID ancien = evenement(locataire, "2024-01-10T08:00:00Z", "2024-01-20T10:00:00Z");
        evenement(locataire, "2025-12-01T08:00:00Z", "2025-12-05T10:00:00Z");
        evenement(locataire, "2024-01-10T08:00:00Z", null);
        evenement(autre, "2024-01-10T08:00:00Z", "2024-01-20T10:00:00Z");

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "EVENEMENTS_SECURITE", LIMITE, 1000);

        // Assert
        assertThat(archivees).isEqualTo(1);
        assertThat(compter("incident.evenement_securite", locataire)).isEqualTo(2);
        assertThat(compter("incident.evenement_securite", autre)).isEqualTo(1);
        Page<DocumentArchiveVue> page = archive.lister(new LocataireId(locataire), Optional.of("EVENEMENTS_SECURITE"), new Pagination(1, 20));
        assertThat(page.elements()).singleElement().satisfies(document -> {
            assertThat(document.sourceId()).isEqualTo(ancien);
            assertThat(document.famille()).isEqualTo("SECURITE");
            assertThat(document.referenceLe()).isEqualTo(Instant.parse("2024-01-20T10:00:00Z"));
        });
        assertThat(archive.contenu(new LocataireId(locataire), page.elements().getFirst().id().toString())).get()
                .extracting(ContenuArchiveVue::contenu).asString().contains("\"ACCES_ANORMAL\"");
    }

    @Test
    void doitArchiverLesConsultationsEtNeRienMontrerAUnAutreTenant() {
        // Arrange
        consultation(locataire, "2024-01-10T10:00:00Z");

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "CONSULTATIONS_SENSIBLES", LIMITE, 1000);

        // Assert
        assertThat(archivees).isEqualTo(1);
        assertThat(archive.lister(new LocataireId(locataire), Optional.empty(), new Pagination(1, 20)).total()).isEqualTo(1);
        assertThat(archive.lister(new LocataireId(autre), Optional.empty(), new Pagination(1, 20)).total()).isZero();
        assertThat(archive.lister(new LocataireId(locataire), Optional.of("EVENEMENTS_SECURITE"), new Pagination(1, 20)).total()).isZero();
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

    @Test
    void doitArchiverEnFamilleAdministrativeLesAvisDAlertesEchusPuisEnDisposer() {
        // Arrange
        avis(locataire, "2024-01-10T10:00:00Z");
        avis(locataire, "2026-01-10T10:00:00Z");
        avis(autre, "2024-01-10T10:00:00Z");

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "AVIS_ALERTES", LIMITE, 1000);

        // Assert
        assertThat(archivees).isEqualTo(1);
        assertThat(compter("pilotage.avis_alerte", locataire)).isEqualTo(1);
        assertThat(compter("pilotage.avis_alerte", autre)).isEqualTo(1);
        assertThat(archive.lister(new LocataireId(locataire), Optional.of("AVIS_ALERTES"), new Pagination(1, 20)).elements())
                .singleElement().satisfies(document -> assertThat(document.famille()).isEqualTo("ADMINISTRATIVE"));
        assertThat(archivage.disposer(new LocataireId(locataire), "AVIS_ALERTES", Instant.now().plusSeconds(60), 1000)).isEqualTo(1);
    }

    @Test
    void doitArchiverEnFamilleAuditLesTracesEchuesDuJournalDesSaisiesDuSeulTenant() {
        // Arrange
        trace(locataire, "2024-01-10T10:00:00Z");
        trace(locataire, "2026-01-10T10:00:00Z");
        trace(autre, "2024-01-10T10:00:00Z");

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "JOURNAL_SAISIES", LIMITE, 1000);

        // Assert
        assertThat(archivees).isEqualTo(1);
        assertThat(compter("audit.trace_saisie", locataire)).isEqualTo(1);
        assertThat(compter("audit.trace_saisie", autre)).isEqualTo(1);
        assertThat(archive.lister(new LocataireId(locataire), Optional.of("JOURNAL_SAISIES"), new Pagination(1, 20)).elements())
                .singleElement().satisfies(document -> assertThat(document.famille()).isEqualTo("AUDIT"));
    }

    @Test
    void doitDisposerDesTracesArchiveesDuJournalDesSaisiesAEcheance() {
        // Arrange
        trace(locataire, "2024-01-10T10:00:00Z");
        archivage.archiver(new LocataireId(locataire), "JOURNAL_SAISIES", LIMITE, 1000);

        // Act
        int disposees = archivage.disposer(new LocataireId(locataire), "JOURNAL_SAISIES", Instant.now().plusSeconds(60), 1000);

        // Assert
        assertThat(disposees).isEqualTo(1);
        assertThat(archive.lister(new LocataireId(locataire), Optional.of("JOURNAL_SAISIES"), new Pagination(1, 20)).elements()).isEmpty();
    }

    @Test
    void doitDetruireLesArchivesEchuesDeLaCategorieSeulement() {
        // Arrange
        evenement(locataire, "2024-01-10T08:00:00Z", "2024-01-20T10:00:00Z");
        consultation(locataire, "2024-01-10T10:00:00Z");
        archivage.archiver(new LocataireId(locataire), "EVENEMENTS_SECURITE", LIMITE, 1000);
        archivage.archiver(new LocataireId(locataire), "CONSULTATIONS_SENSIBLES", LIMITE, 1000);

        // Act
        int detruites = archivage.disposer(new LocataireId(locataire), "EVENEMENTS_SECURITE", Instant.now().plusSeconds(60), 1000);

        // Assert
        assertThat(detruites).isEqualTo(1);
        assertThat(archive.lister(new LocataireId(locataire), Optional.empty(), new Pagination(1, 20)).elements())
                .singleElement().extracting(DocumentArchiveVue::categorie).isEqualTo("CONSULTATIONS_SENSIBLES");
    }

    @Test
    void doitArchiverLesNotificationsTermineesSeulement() {
        // Arrange
        notification(locataire, "ENVOYEE", "2024-01-10T10:00:00Z");
        notification(locataire, "ECHEC", "2024-01-11T10:00:00Z");
        notification(locataire, "EN_ATTENTE", "2024-01-12T10:00:00Z");

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "NOTIFICATIONS", LIMITE, 1000);

        // Assert
        assertThat(archivees).isEqualTo(2);
        assertThat(compter("notification.notification", locataire)).isEqualTo(1);
        assertThat(archive.lister(new LocataireId(locataire), Optional.of("NOTIFICATIONS"), new Pagination(1, 20)).elements())
                .extracting(DocumentArchiveVue::categorie, DocumentArchiveVue::famille)
                .containsOnly(tuple("NOTIFICATIONS", "ADMINISTRATIVE"));
    }

    @Test
    void doitRefuserUneCategorieHorsListeBlanche() {
        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class)
                .isThrownBy(() -> archivage.archiver(new LocataireId(locataire), "RECETTES", LIMITE, 1000));
    }

    @Test
    void doitRefuserDeDisposerDUneCategorieHorsListeBlanche() {
        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class)
                .isThrownBy(() -> archivage.disposer(new LocataireId(locataire), "RECETTES", LIMITE, 1000));
    }

    @Test
    void doitRendreVideUnDocumentInconnu() {
        // Act
        Optional<ContenuArchiveVue> contenu = archive.contenu(new LocataireId(locataire), UUID.randomUUID().toString());

        // Assert
        assertThat(contenu).isEmpty();
    }

    private void consultation(UUID tenant, String horodatage) {
        proprietaire().sql("INSERT INTO audit.consultation_sensible (locataire_id, id, acteur, nature, personne_id, element_id, horodatage) "
                + "VALUES (?, ?, 'archiviste', 'DEMASQUAGE_IDENTIFIANT', ?, ?, ?::timestamptz)").params(tenant, UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), horodatage).update();
    }

    private void avis(UUID tenant, String emisLe) {
        proprietaire().sql("INSERT INTO pilotage.avis_alerte (locataire_id, id, destinataire, cle, type, site_id, emis_le) "
                + "VALUES (:l, :id, 'jtremblay', :cle, 'DATE_LIMITE', :site, CAST(:e AS timestamptz))").param("l", tenant)
                .param("id", UUID.randomUUID()).param("cle", "DATE_LIMITE:" + UUID.randomUUID()).param("site", UUID.randomUUID())
                .param("e", emisLe).update();
    }

    private void trace(UUID tenant, String saisieLe) {
        proprietaire().sql("INSERT INTO audit.trace_saisie (locataire_id, id, nature, objet, site_id, jour, valeur, contenu, auteur, saisie_le) "
                + "VALUES (:l, :id, 'prevision.presence-reelle', :o, :s, DATE '2024-01-09', 143, '{}'::jsonb, 'jtremblay', "
                + "CAST(:le AS timestamptz))").param("l", tenant).param("id", UUID.randomUUID()).param("o", "objet-" + UUID.randomUUID())
                .param("s", UUID.randomUUID()).param("le", saisieLe).update();
    }

    private void acces(UUID tenant, String horodatage) {
        proprietaire().sql("INSERT INTO identite.journal_acces (locataire_id, id, horodatage, nature, sujet, methode, origine) "
                + "VALUES (:l, :id, CAST(:h AS timestamptz), 'CONNEXION', 'jtremblay', 'ANNUAIRE', '10.20.0.7')").param("l", tenant)
                .param("id", UUID.randomUUID()).param("h", horodatage).update();
    }

    private UUID evenement(UUID tenant, String signaleLe, String closLe) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO incident.evenement_securite (locataire_id, id, nature, acteur_en_cause, signale_le, rubriques, "
                + "rapport, clos_le) VALUES (:l, :id, 'ACCES_ANORMAL', 'jtremblay', CAST(:s AS timestamptz), '{}'::jsonb, "
                + "CAST(:r AS jsonb), CAST(:c AS timestamptz))").param("l", tenant).param("id", id).param("s", signaleLe)
                .param("r", closLe == null ? null : "{\"conclusion\": \"sans suite\"}").param("c", closLe).update();
        return id;
    }

    private void notification(UUID tenant, String statut, String preparee) {
        proprietaire().sql("INSERT INTO notification.notification (locataire_id, id, type, destinataire, statut, tentatives, preparee) "
                + "VALUES (?, ?, 'EVENEMENT_SECURITE', 'x@exemple.ca', ?, 1, ?::timestamptz)").params(tenant, UUID.randomUUID(), statut,
                preparee).update();
    }

    private long compter(String table, UUID tenant) {
        return proprietaire().sql("SELECT count(*) FROM " + table + " WHERE locataire_id = ?").param(tenant).query(Long.class).single();
    }
}
