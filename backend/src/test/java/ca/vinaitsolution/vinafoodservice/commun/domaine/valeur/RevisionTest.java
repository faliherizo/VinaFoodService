package ca.vinaitsolution.vinafoodservice.commun.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Verrou optimiste du domaine (EF-03, ADR 0040) : version, révision, modification. */
class RevisionTest {

    private static final Acteur CREATRICE = new Acteur("creatrice");
    private static final Acteur MODIFICATEUR = new Acteur("modificateur");
    private static final Instant CREE_LE = Instant.parse("2026-11-20T09:00:00Z");
    private static final Instant MODIFIE_LE = Instant.parse("2026-11-27T14:03:00Z");

    @Test
    void doitCommencerALaVersionZeroSigneeDeSonAuteur() {
        // Act
        Revision initiale = Revision.initiale(CREATRICE, CREE_LE);

        // Assert
        assertThat(initiale).isEqualTo(new Revision(new VersionAgregat(0), Optional.of(CREATRICE), CREE_LE));
    }

    @Test
    void doitSucederParLaVersionSuivanteSigneeDuModificateur() {
        // Arrange
        Revision initiale = Revision.initiale(CREATRICE, CREE_LE);

        // Act
        Revision suivante = initiale.succeder(new Modification(VersionAgregat.INITIALE, MODIFICATEUR, MODIFIE_LE));

        // Assert
        assertThat(suivante).isEqualTo(new Revision(new VersionAgregat(1), Optional.of(MODIFICATEUR), MODIFIE_LE));
    }

    @Test
    void doitRefuserUneModificationPrepareeSurUneVersionDepasseeEnPortantLaRevisionCourante() {
        // Arrange
        Revision courante = new Revision(new VersionAgregat(4), Optional.of(CREATRICE), CREE_LE);
        Modification perimee = new Modification(new VersionAgregat(3), MODIFICATEUR, MODIFIE_LE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> courante.succeder(perimee))
                .satisfies(exception -> {
                    assertThat(exception.sujetAuteur()).contains("creatrice");
                    assertThat(exception.modifieLe()).isEqualTo(CREE_LE);
                    assertThat(exception.code()).isEqualTo("commun.conflit.modification-concurrente");
                    assertThat(exception.getMessage()).doesNotContain("creatrice");
                });
    }

    @Test
    void doitRefuserUneModificationPrepareeSurUneVersionFuture() {
        // Arrange
        Revision courante = Revision.initiale(CREATRICE, CREE_LE);
        Modification future = new Modification(new VersionAgregat(1), MODIFICATEUR, MODIFIE_LE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> courante.succeder(future));
    }

    @Test
    void doitAdmettreUneRevisionSansAuteurPourUneDonneeAnterieureAuSuivi() {
        // Act
        Revision anterieure = new Revision(VersionAgregat.INITIALE, Optional.empty(), CREE_LE);

        // Assert
        assertThat(anterieure.auteur()).isEmpty();
    }

    @Test
    void doitExigerLaVersionDeLaRevision() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Revision(null, Optional.empty(), CREE_LE)).withMessage("version");
    }

    @Test
    void doitExigerLAuteurFacultatifDeLaRevision() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Revision(VersionAgregat.INITIALE, null, CREE_LE))
                .withMessage("auteur");
    }

    @Test
    void doitExigerLInstantDeLaRevision() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Revision(VersionAgregat.INITIALE, Optional.empty(), null))
                .withMessage("le");
    }

    @Test
    void doitExigerLaVersionLueDeLaModification() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Modification(null, MODIFICATEUR, MODIFIE_LE)).withMessage("versionLue");
    }

    @Test
    void doitExigerLAuteurDeLaModification() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Modification(VersionAgregat.INITIALE, null, MODIFIE_LE))
                .withMessage("auteur");
    }

    @Test
    void doitExigerLInstantDeLaModification() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Modification(VersionAgregat.INITIALE, MODIFICATEUR, null))
                .withMessage("le");
    }

    @Test
    void doitExigerLaRevisionCouranteDansLeConflit() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ModificationConcurrente(null, MODIFIE_LE)).withMessage("sujetAuteur");
    }

    @Test
    void doitExigerLInstantDeLaVersionCouranteDansLeConflit() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ModificationConcurrente(Optional.empty(), null)).withMessage("modifieLe");
    }

    @Test
    void doitRefuserUneVersionNegative() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new VersionAgregat(-1));
    }

    @Test
    void doitRefuserDeDepasserLaDerniereVersionRepresentable() {
        // Arrange
        VersionAgregat derniere = new VersionAgregat(Long.MAX_VALUE);

        // Act & Assert
        assertThatExceptionOfType(ArithmeticException.class).isThrownBy(derniere::suivante);
    }
}
