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
    void doitDetruireLesTracesTermineesAnterieuresSeulement() {
        // Arrange
        UUID connecteur = connecteur(locataire);
        message(locataire, connecteur, "TRAITE", "2026-09-01T00:00:00Z");
        message(locataire, connecteur, "SANS_EFFET", "2026-09-02T00:00:00Z");
        message(locataire, connecteur, "EXCEPTION", "2026-09-03T00:00:00Z");
        message(locataire, connecteur, "TRAITE", "2026-10-05T00:00:00Z");
        message(autre, connecteur(autre), "TRAITE", "2026-09-01T00:00:00Z");

        // Act
        int detruites = destruction.detruire(new LocataireId(locataire), "TRACES_MESSAGES", LIMITE, 1000);

        // Assert
        assertThat(detruites).isEqualTo(2);
        assertThat(compter("integration.message", locataire)).isEqualTo(2);
        assertThat(compter("integration.message", autre)).isEqualTo(1);
    }

    @Test
    void doitDetruireLesMessagesRestesEnQuarantaineEtLeurContenuChiffre() {
        // Arrange
        UUID connecteur = connecteur(locataire);
        UUID ancien = message(locataire, connecteur, "EXCEPTION", "2026-09-03T00:00:00Z");
        proprietaire().sql("INSERT INTO integration.quarantaine (locataire_id, message_id, contenu_chiffre, conserve_le) "
                + "VALUES (:l, :m, 'v1:AAAA', now())").param("l", locataire).param("m", ancien).update();
        message(locataire, connecteur, "TRAITE", "2026-09-01T00:00:00Z");
        message(locataire, connecteur, "EXCEPTION", "2026-10-05T00:00:00Z");

        // Act
        int detruites = destruction.detruire(new LocataireId(locataire), "QUARANTAINE_MESSAGES", LIMITE, 1000);

        // Assert
        assertThat(detruites).isEqualTo(1);
        assertThat(compter("integration.message", locataire)).isEqualTo(2);
        assertThat(compter("integration.quarantaine", locataire)).isZero();
    }

    @Test
    void doitDetruireAvecLaQuarantaineUneTraceReserveeOrpheline() {
        // Arrange
        UUID connecteur = connecteur(locataire);
        message(locataire, connecteur, "RECU", "2026-09-04T00:00:00Z");
        message(locataire, connecteur, "RECU", "2026-10-05T00:00:00Z");

        // Act
        int detruites = destruction.detruire(new LocataireId(locataire), "QUARANTAINE_MESSAGES", LIMITE, 1000);

        // Assert
        assertThat(detruites).isEqualTo(1);
        assertThat(compter("integration.message", locataire)).isEqualTo(1);
    }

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

    /** retention:007 reprend les fonctions de retention:006 (VM-04b) : la quarantaine étendue aux traces RECU et le journal des accès. */
    @Test
    void doitPurgerLaQuarantaineReserveeEtLeJournalDesAccesApresLaDerniereMigration() {
        // Arrange
        UUID connecteur = connecteur(locataire);
        message(locataire, connecteur, "RECU", "2026-09-04T00:00:00Z");
        message(locataire, connecteur, "EXCEPTION", "2026-09-05T00:00:00Z");
        acces(locataire, "2024-06-01T00:00:00Z");

        // Act
        int quarantaine = destruction.detruire(new LocataireId(locataire), "QUARANTAINE_MESSAGES", LIMITE, 1000);

        // Assert
        assertThat(quarantaine).isEqualTo(2);
        assertThat(destruction.detruire(new LocataireId(locataire), "JOURNAL_ACCES", LIMITE, 1000)).isEqualTo(1);
        assertThat(compter("integration.message", locataire)).isZero();
        assertThat(compter("identite.journal_acces", locataire)).isZero();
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
    void doitRefuserUneCategorieHorsListeBlanche() {
        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> destruction.detruire(new LocataireId(locataire),
                "PATIENTS; DROP TABLE patient.patient", LIMITE, 10));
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

    private UUID connecteur(UUID tenant) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO integration.connecteur (locataire_id, id, code, nom, systeme_source, installation_id, type_dossier, "
                + "actif) VALUES (:l, :id, :code, 'Essai', 'CLINIBASE', :i, 'DOSSIER', true)").param("l", tenant).param("id", id)
                .param("code", "C-" + id.toString().substring(0, 8)).param("i", UUID.randomUUID()).update();
        return id;
    }

    private UUID message(UUID tenant, UUID connecteur, String statut, String recu) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO integration.message (locataire_id, id, connecteur_id, controle, evenement, statut, recu_le) "
                + "VALUES (:l, :id, :c, :controle, 'A01', :s, CAST(:r AS timestamptz))").param("l", tenant).param("id", id)
                .param("c", connecteur).param("controle", UUID.randomUUID().toString().substring(0, 20)).param("s", statut).param("r", recu)
                .update();
        return id;
    }

    private void notification(UUID tenant, String statut, String preparee) {
        proprietaire().sql("INSERT INTO notification.notification (locataire_id, id, type, destinataire, statut, tentatives, preparee) "
                + "VALUES (:l, :id, 'ALERTE_PORTEUR', 'a@exemple.ca', :s, 1, CAST(:p AS timestamptz))").param("l", tenant)
                .param("id", UUID.randomUUID()).param("s", statut).param("p", preparee).update();
    }

    private void consultation(UUID tenant, String horodatage) {
        proprietaire().sql("INSERT INTO audit.consultation_sensible (locataire_id, id, acteur, nature, patient_id, element_id, horodatage) "
                + "VALUES (:l, :id, 'admin-1', 'DEMASQUAGE', :p, :e, CAST(:h AS timestamptz))").param("l", tenant).param("id", UUID.randomUUID())
                .param("p", UUID.randomUUID()).param("e", UUID.randomUUID()).param("h", horodatage).update();
    }

    private void acces(UUID tenant, String horodatage) {
        proprietaire().sql("INSERT INTO identite.journal_acces (locataire_id, id, horodatage, nature, sujet, methode, origine) "
                + "VALUES (:l, :id, CAST(:h AS timestamptz), 'CONNEXION', 'jtremblay', 'ANNUAIRE', '10.20.0.7')").param("l", tenant)
                .param("id", UUID.randomUUID()).param("h", horodatage).update();
    }

    private long compter(String table, UUID tenant) {
        return proprietaire().sql("SELECT count(*) FROM " + table + " WHERE locataire_id = :l").param("l", tenant).query(Long.class).single();
    }
}
