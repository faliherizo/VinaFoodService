package ca.vinaitsolution.vinafoodservice.retention.domaine;

import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.OperationConservation;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.OrigineOperation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.DureesRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.Purge;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.PermissionRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.PurgeId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.retention.doublure.RetentionFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Règles du domaine de la rétention (MT-08 b) : bornes par catégorie (CA-4), aucune durée par défaut (CA-2), purge consignée. */
class RetentionDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());

    @ParameterizedTest
    @CsvSource({"TRACES_MESSAGES, 30, true", "TRACES_MESSAGES, 29, false", "TRACES_MESSAGES, 3650, true", "TRACES_MESSAGES, 3651, false",
        "CONSULTATIONS_SENSIBLES, 364, false", "CONSULTATIONS_SENSIBLES, 365, true", "NOTIFICATIONS, 30, true"})
    void doitBornerLaDureeParCategorie(CategorieRetention categorie, int jours, boolean admise) {
        // Act
        boolean resultat = categorie.admet(jours);

        // Assert
        assertThat(resultat).isEqualTo(admise);
    }

    @Test
    void doitTrouverUneCategorieParSonNom() {
        // Act
        Optional<CategorieRetention> categorie = CategorieRetention.parNom("NOTIFICATIONS");

        // Assert
        assertThat(categorie).contains(CategorieRetention.NOTIFICATIONS);
        assertThat(CategorieRetention.parNom("PATIENTS")).isEmpty();
        assertThat(CategorieRetention.CONSULTATIONS_SENSIBLES.minimum()).isEqualTo(365);
        assertThat(CategorieRetention.CONSULTATIONS_SENSIBLES.maximum()).isEqualTo(3650);
        assertThat(PermissionRetention.ADMINISTRER.code()).isEqualTo("retention.administrer");
    }

    @Test
    void doitCalculerLaDateLimiteDUneCategorieDotee() {
        // Arrange
        DureesRetention politique = new DureesRetention(LOCATAIRE, Map.of(CategorieRetention.TRACES_MESSAGES, 30));

        // Act
        Optional<Instant> limite = politique.limite(CategorieRetention.TRACES_MESSAGES, MAINTENANT);

        // Assert
        assertThat(limite).contains(Instant.parse("2026-10-13T03:00:00Z"));
        assertThat(politique.limite(CategorieRetention.NOTIFICATIONS, MAINTENANT)).isEmpty();
        assertThat(DureesRetention.aucune(LOCATAIRE).durees()).isEmpty();
    }

    @Test
    void doitRefuserUnePolitiqueHorsBornes() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DureesRetention(LOCATAIRE,
                Map.of(CategorieRetention.CONSULTATIONS_SENSIBLES, 10)));
    }

    @Test
    void doitRefuserUnePolitiqueSansTenant() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> DureesRetention.aucune(null));
    }

    @Test
    void doitRefuserDeConsignerUnePurgeVide() {
        // Arrange
        PurgeId id = new PurgeId(UUID.randomUUID());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Purge(id, LOCATAIRE, CategorieRetention.NOTIFICATIONS, MAINTENANT, 0,
                MAINTENANT, OrigineOperation.tache(OperationConservation.DESTRUCTION)));
    }

    @Test
    void doitRefuserUnePurgeIncomplete() {
        // Arrange
        PurgeId id = new PurgeId(UUID.randomUUID());

        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Purge(id, LOCATAIRE, CategorieRetention.NOTIFICATIONS, MAINTENANT, 1, null,
                OrigineOperation.tache(OperationConservation.DESTRUCTION)));
    }

    @Test
    void doitRefuserUnIdentifiantDePurgeAbsent() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new PurgeId(null));
    }

    @Test
    void doitAppliquerUnAnAuxMessagesEnQuarantaineTantQueLeTenantNAFixeAucuneDuree() {
        // Arrange
        DureesRetention politique = DureesRetention.aucune(LOCATAIRE);

        // Act
        Optional<Instant> limite = politique.limite(CategorieRetention.QUARANTAINE_MESSAGES, MAINTENANT);

        // Assert
        assertThat(limite).contains(MAINTENANT.minus(java.time.Duration.ofDays(365)));
        assertThat(politique.limite(CategorieRetention.TRACES_MESSAGES, MAINTENANT)).isEmpty();
    }

    @Test
    void doitPrefererLaDureeDuTenantALaDureeParDefaut() {
        // Arrange
        DureesRetention politique = new DureesRetention(LOCATAIRE, Map.of(CategorieRetention.QUARANTAINE_MESSAGES, 30));

        // Act
        Optional<Instant> limite = politique.limite(CategorieRetention.QUARANTAINE_MESSAGES, MAINTENANT);

        // Assert
        assertThat(limite).contains(MAINTENANT.minus(java.time.Duration.ofDays(30)));
        assertThat(CategorieRetention.QUARANTAINE_MESSAGES.parDefaut()).contains(365);
    }

    @Test
    void doitBornerLeJournalDesAccesEntreUnEtDixAnsEtLeGarderDeuxAnsSansDureeDuTenant() {
        // Arrange
        DureesRetention politique = DureesRetention.aucune(LOCATAIRE);

        // Act
        Optional<Instant> limite = politique.limite(CategorieRetention.JOURNAL_ACCES, MAINTENANT);

        // Assert
        assertThat(limite).contains(MAINTENANT.minus(java.time.Duration.ofDays(730)));
        assertThat(CategorieRetention.JOURNAL_ACCES.admet(364)).isFalse();
        assertThat(CategorieRetention.JOURNAL_ACCES.admet(365)).isTrue();
        assertThat(CategorieRetention.JOURNAL_ACCES.admet(3651)).isFalse();
    }
}
