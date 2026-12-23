package ca.vinaitsolution.vinafoodservice.retention.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.retention.application.port.Destruction;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Fonction {@code retention.purger} (ADR 0015) sur lignes antidatées : états terminés seulement (CA-1), autre tenant intact (CA-T),
 * lot borné, catégorie inconnue et tenant étranger refusés ; le rôle applicatif n'a aucun DELETE direct.
 */
class PurgeAdaptateurTest extends IntegrationPostgres {

    private static final Instant LIMITE = Instant.parse("2026-10-01T00:00:00Z");
    private final UUID locataire = UUID.randomUUID();
    private final UUID autre = UUID.randomUUID();

    @Autowired
    private Destruction destruction;

    @Autowired
    private PorteeLocataire portee;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private EntityManager entites;

    @Autowired
    private JdbcClient applicatif;

    @Test
    void doitDetruireParLotsLesNotificationsTermineesEtGarderLesAttentes() {
        // Arrange
        notification(locataire, "ENVOYEE", "2026-09-01T00:00:00Z");
        notification(locataire, "ECHEC", "2026-09-02T00:00:00Z");
        notification(locataire, "EN_ATTENTE", "2026-09-03T00:00:00Z");

        // Act
        int premierLot = destruction.detruire(new LocataireId(locataire), "NOTIFICATIONS", LIMITE, 1);

        // Assert
        assertThat(premierLot).isEqualTo(1);
        assertThat(destruction.detruire(new LocataireId(locataire), "NOTIFICATIONS", LIMITE, 1000)).isEqualTo(1);
        assertThat(compter("notification.notification", locataire)).isEqualTo(1);
    }

    @Test
    void doitDetruireLesConsultationsAnterieures() {
        // Arrange
        consultation(locataire, "2025-01-01T00:00:00Z");
        consultation(locataire, "2026-10-02T00:00:00Z");

        // Act
        int detruites = destruction.detruire(new LocataireId(locataire), "CONSULTATIONS_SENSIBLES", LIMITE, 1000);

        // Assert
        assertThat(detruites).isEqualTo(1);
        assertThat(compter("audit.consultation_sensible", locataire)).isEqualTo(1);
    }

    @Test
    void doitDetruireLesEntreesEchuesDuJournalDesAccesDuSeulTenant() {
        // Arrange
        acces(locataire, "2024-06-01T00:00:00Z");
        acces(locataire, "2026-10-02T00:00:00Z");
        acces(autre, "2024-06-01T00:00:00Z");

        // Act
        int detruites = destruction.detruire(new LocataireId(locataire), "JOURNAL_ACCES", LIMITE, 1000);

        // Assert
        assertThat(detruites).isEqualTo(1);
        assertThat(compter("identite.journal_acces", locataire)).isEqualTo(1);
        assertThat(compter("identite.journal_acces", autre)).isEqualTo(1);
    }

    @Test
    void doitDetruireParLotsLesAvisDAlertesEchusLusOuNonDuSeulTenant() {
        // Arrange
        avis(locataire, "2026-07-01T00:00:00Z", true);
        avis(locataire, "2026-07-02T00:00:00Z", false);
        avis(locataire, "2026-10-02T00:00:00Z", false);
        avis(autre, "2026-07-01T00:00:00Z", false);

        // Act
        int premierLot = destruction.detruire(new LocataireId(locataire), "AVIS_ALERTES", LIMITE, 1);

        // Assert
        assertThat(premierLot).isEqualTo(1);
        assertThat(destruction.detruire(new LocataireId(locataire), "AVIS_ALERTES", LIMITE, 1000)).isEqualTo(1);
        assertThat(proprietaire().sql("SELECT emis_le FROM pilotage.avis_alerte WHERE locataire_id = :l").param("l", locataire)
                .query(java.time.OffsetDateTime.class).single().toInstant()).isEqualTo(Instant.parse("2026-10-02T00:00:00Z"));
        assertThat(compter("pilotage.avis_alerte", autre)).isEqualTo(1);
    }

    @Test
    void doitDetruireAuPlusUnLotDeTracesEchuesDuJournalDesSaisies() {
        // Arrange
        trace(locataire, "2024-06-01T00:00:00Z");
        trace(locataire, "2024-06-02T00:00:00Z");

        // Act
        int detruites = destruction.detruire(new LocataireId(locataire), "JOURNAL_SAISIES", LIMITE, 1);

        // Assert
        assertThat(detruites).isEqualTo(1);
        assertThat(compter("audit.trace_saisie", locataire)).isEqualTo(1);
    }

    @Test
    void doitDetruireLesTracesEchuesDuJournalDesSaisiesDuSeulTenant() {
        // Arrange
        trace(locataire, "2024-06-01T00:00:00Z");
        trace(locataire, "2024-06-02T00:00:00Z");
        trace(locataire, "2026-10-02T00:00:00Z");
        trace(autre, "2024-06-01T00:00:00Z");

        // Act
        int detruites = destruction.detruire(new LocataireId(locataire), "JOURNAL_SAISIES", LIMITE, 1000);

        // Assert
        assertThat(detruites).isEqualTo(2);
        assertThat(proprietaire().sql("SELECT saisie_le FROM audit.trace_saisie WHERE locataire_id = :l").param("l", locataire)
                .query(java.time.OffsetDateTime.class).single().toInstant()).isEqualTo(Instant.parse("2026-10-02T00:00:00Z"));
        assertThat(compter("audit.trace_saisie", autre)).isEqualTo(1);
    }

    @Test
    void doitRefuserAuRoleApplicatifToutDeleteDirectDuJournalDesSaisies() {
        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> transaction.executeWithoutResult(etat -> {
            portee.appliquer(new LocataireId(locataire));
            applicatif.sql("DELETE FROM audit.trace_saisie").update();
        }));
    }

    @Test
    void doitRefuserAuRoleApplicatifToutDeleteDirectDesAvisDAlertes() {
        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> transaction.executeWithoutResult(etat -> {
            portee.appliquer(new LocataireId(locataire));
            applicatif.sql("DELETE FROM pilotage.avis_alerte").update();
        }));
    }

    @Test
    void doitRefuserAuRoleApplicatifToutDeleteDirectDuJournalDesAcces() {
        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> transaction.executeWithoutResult(etat -> {
            portee.appliquer(new LocataireId(locataire));
            applicatif.sql("DELETE FROM identite.journal_acces").update();
        }));
    }

    @Test
    void doitRefuserDeDetruireDirectementUneCategorieProtegee() {
        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> destruction.detruire(new LocataireId(locataire),
                "EVENEMENTS_SECURITE", LIMITE, 10));
    }

    @Test
    void doitRefuserUneCategorieHorsListeBlanche() {
        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> destruction.detruire(new LocataireId(locataire),
                "RECETTES; DROP TABLE identite.utilisateur", LIMITE, 10));
    }

    @Test
    void doitRefuserLaPurgeDUnTenantAutreQueCeluiDeLaTransaction() {
        // Act & Assert
        assertThatExceptionOfType(PersistenceException.class).isThrownBy(() -> transaction.executeWithoutResult(etat -> {
            portee.appliquer(new LocataireId(autre));
            appelerPour(locataire);
        }));
    }

    @Test
    void doitRefuserUnLotHorsBornes() {
        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> destruction.detruire(new LocataireId(locataire),
                "NOTIFICATIONS", LIMITE, 5001));
    }

    @Test
    void doitRefuserToutDeleteDirectAuRoleApplicatif() {
        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> transaction.executeWithoutResult(etat -> {
            portee.appliquer(new LocataireId(locataire));
            applicatif.sql("DELETE FROM notification.notification").update();
        }));
    }

    /** Appel direct de la fonction, sous la portée déjà appliquée, pour un autre tenant que celui de la transaction. */
    private void appelerPour(UUID cible) {
        entites.createNativeQuery("SELECT retention.purger('NOTIFICATIONS', :l, now(), 10)").setParameter("l", cible)
                .getSingleResult();
    }

    private void notification(UUID tenant, String statut, String preparee) {
        proprietaire().sql("INSERT INTO notification.notification (locataire_id, id, type, destinataire, statut, tentatives, preparee) "
                + "VALUES (:l, :id, 'EVENEMENT_SECURITE', 'a@exemple.ca', :s, 1, CAST(:p AS timestamptz))").param("l", tenant)
                .param("id", UUID.randomUUID()).param("s", statut).param("p", preparee).update();
    }

    private void consultation(UUID tenant, String horodatage) {
        proprietaire().sql("INSERT INTO audit.consultation_sensible (locataire_id, id, acteur, nature, personne_id, element_id, horodatage) "
                + "VALUES (:l, :id, 'admin-1', 'DEMASQUAGE', :p, :e, CAST(:h AS timestamptz))").param("l", tenant).param("id", UUID.randomUUID())
                .param("p", UUID.randomUUID()).param("e", UUID.randomUUID()).param("h", horodatage).update();
    }

    private void acces(UUID tenant, String horodatage) {
        proprietaire().sql("INSERT INTO identite.journal_acces (locataire_id, id, horodatage, nature, sujet, methode, origine) "
                + "VALUES (:l, :id, CAST(:h AS timestamptz), 'CONNEXION', 'jtremblay', 'ANNUAIRE', '10.20.0.7')").param("l", tenant)
                .param("id", UUID.randomUUID()).param("h", horodatage).update();
    }

    private void avis(UUID tenant, String emisLe, boolean estLu) {
        proprietaire().sql("INSERT INTO pilotage.avis_alerte (locataire_id, id, destinataire, cle, type, site_id, emis_le, lu_le) "
                + "VALUES (:l, :id, 'jtremblay', :cle, 'DATE_LIMITE', :site, CAST(:e AS timestamptz), "
                + "CASE WHEN :lu THEN CAST(:e AS timestamptz) END)").param("l", tenant).param("id", UUID.randomUUID())
                .param("cle", "DATE_LIMITE:" + UUID.randomUUID()).param("site", UUID.randomUUID()).param("e", emisLe).param("lu", estLu)
                .update();
    }

    private void trace(UUID tenant, String saisieLe) {
        proprietaire().sql("INSERT INTO audit.trace_saisie (locataire_id, id, nature, objet, site_id, jour, valeur, contenu, auteur, saisie_le) "
                + "VALUES (:l, :id, 'prevision.presence-reelle', :o, :s, DATE '2024-05-31', 143, '{}'::jsonb, 'jtremblay', "
                + "CAST(:le AS timestamptz))").param("l", tenant).param("id", UUID.randomUUID()).param("o", "objet-" + UUID.randomUUID())
                .param("s", UUID.randomUUID()).param("le", saisieLe).update();
    }

    private long compter(String table, UUID tenant) {
        return proprietaire().sql("SELECT count(*) FROM " + table + " WHERE locataire_id = :l").param("l", tenant).query(Long.class).single();
    }
}
