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
    @CsvSource({"NOTIFICATIONS, 30, true", "NOTIFICATIONS, 29, false", "NOTIFICATIONS, 3650, true", "NOTIFICATIONS, 3651, false",
        "CONSULTATIONS_SENSIBLES, 364, false", "CONSULTATIONS_SENSIBLES, 365, true", "EVENEMENTS_SECURITE, 364, false"})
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
        assertThat(CategorieRetention.parNom("RECETTES")).isEmpty();
        assertThat(CategorieRetention.CONSULTATIONS_SENSIBLES.minimum()).isEqualTo(365);
        assertThat(CategorieRetention.CONSULTATIONS_SENSIBLES.maximum()).isEqualTo(3650);
        assertThat(PermissionRetention.ADMINISTRER.code()).isEqualTo("retention.administrer");
    }

    @Test
    void doitCalculerLaDateLimiteDUneCategorieDotee() {
        // Arrange
        DureesRetention politique = new DureesRetention(LOCATAIRE, Map.of(CategorieRetention.NOTIFICATIONS, 30));

        // Act
        Optional<Instant> limite = politique.limite(CategorieRetention.NOTIFICATIONS, MAINTENANT);

        // Assert
        assertThat(limite).contains(Instant.parse("2026-10-13T03:00:00Z"));
        assertThat(politique.limite(CategorieRetention.CONSULTATIONS_SENSIBLES, MAINTENANT)).isEmpty();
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
    void doitPrefererLaDureeDuTenantALaDureeParDefaut() {
        // Arrange
        DureesRetention politique = new DureesRetention(LOCATAIRE, Map.of(CategorieRetention.JOURNAL_ACCES, 400));

        // Act
        Optional<Instant> limite = politique.limite(CategorieRetention.JOURNAL_ACCES, MAINTENANT);

        // Assert
        assertThat(limite).contains(MAINTENANT.minus(java.time.Duration.ofDays(400)));
        assertThat(CategorieRetention.NOTIFICATIONS.parDefaut()).isEmpty();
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

    @Test
    void doitBornerLesAvisDAlertesEntreUneSemaineEtDeuxAnsEtLesGarderQuatreVingtDixJoursSansDureeDuTenant() {
        // Arrange
        DureesRetention politique = DureesRetention.aucune(LOCATAIRE);

        // Act
        Optional<Instant> limite = politique.limite(CategorieRetention.AVIS_ALERTES, MAINTENANT);

        // Assert
        assertThat(limite).contains(MAINTENANT.minus(java.time.Duration.ofDays(90)));
        assertThat(CategorieRetention.AVIS_ALERTES.admet(6)).isFalse();
        assertThat(CategorieRetention.AVIS_ALERTES.admet(7)).isTrue();
        assertThat(CategorieRetention.AVIS_ALERTES.admet(730)).isTrue();
        assertThat(CategorieRetention.AVIS_ALERTES.admet(731)).isFalse();
        assertThat(politique.archive(CategorieRetention.AVIS_ALERTES)).isFalse();
    }

    @Test
    void doitGarderLeJournalDesSaisiesDeuxAnsSansArchivageSansDureeDuTenant() {
        // Arrange
        DureesRetention politique = DureesRetention.aucune(LOCATAIRE);

        // Act
        Optional<Instant> limite = politique.limite(CategorieRetention.JOURNAL_SAISIES, MAINTENANT);

        // Assert
        assertThat(limite).contains(MAINTENANT.minus(java.time.Duration.ofDays(730)));
        assertThat(politique.archive(CategorieRetention.JOURNAL_SAISIES)).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"364, false", "365, true", "3650, true", "3651, false"})
    void doitBornerLaDureeDuJournalDesSaisiesEntreUnEtDixAns(int jours, boolean admise) {
        // Act
        boolean admet = CategorieRetention.JOURNAL_SAISIES.admet(jours);

        // Assert
        assertThat(admet).isEqualTo(admise);
    }

    @Test
    void doitPrefererALaDureeParDefautDuJournalDesSaisiesCelleDuTenant() {
        // Arrange
        DureesRetention politique = new DureesRetention(LOCATAIRE, Map.of(CategorieRetention.JOURNAL_SAISIES, 1095),
                Map.of(CategorieRetention.JOURNAL_SAISIES, 365));

        // Act
        Optional<Instant> limite = politique.limite(CategorieRetention.JOURNAL_SAISIES, MAINTENANT);

        // Assert
        assertThat(limite).contains(MAINTENANT.minus(java.time.Duration.ofDays(1095)));
        assertThat(politique.archive(CategorieRetention.JOURNAL_SAISIES)).isTrue();
    }
}
