package ca.vinaitsolution.vinafoodservice.retention.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.Disposition;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.DureesRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DispositionDejaApprouvee;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DispositionIntrouvable;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DispositionRefusee;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DocumentArchiveIntrouvable;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.DispositionId;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.FamilleConservation;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.OperationConservation;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.OrigineOperation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Familles, durées d'archivage et dispositions (MT-08 c, règles 1, 2 et 4 ; ADR 0031). */
class ConservationDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Instant MAINTENANT = Instant.parse("2026-11-12T03:00:00Z");
    private static final Acteur DEMANDEUR = new Acteur("archiviste-1");

    private static Disposition.Demande demande(CategorieRetention categorie) {
        return new Disposition.Demande(new DispositionId(UUID.randomUUID()), LOCATAIRE, categorie, DEMANDEUR, MAINTENANT);
    }

    @ParameterizedTest(name = "{0} → {1}, protégée : {2}")
    @CsvSource({"SEJOURS_CLOS, CLINIQUE, true", "TRACES_MESSAGES, ADMINISTRATIVE, false", "CONSULTATIONS_SENSIBLES, AUDIT, false",
            "JOURNAL_ACCES, AUDIT, false"})
    void doitRattacherChaqueCategorieASaFamille(CategorieRetention categorie, FamilleConservation famille, boolean estProtegee) {
        // Act
        FamilleConservation rattachee = categorie.famille();

        // Assert
        assertThat(rattachee).isEqualTo(famille);
        assertThat(rattachee.estProtegee()).isEqualTo(estProtegee);
    }

    @Test
    void doitProtegerLaFamilleSurveillance() {
        // Act
        boolean estProtegee = FamilleConservation.SURVEILLANCE.estProtegee();

        // Assert
        assertThat(estProtegee).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"29, false", "30, true", "36500, true", "36501, false"})
    void doitBornerLaDureeDArchivage(int jours, boolean estAdmise) {
        // Act
        boolean admise = CategorieRetention.admetArchivage(jours);

        // Assert
        assertThat(admise).isEqualTo(estAdmise);
    }

    @Test
    void doitRefuserUneDureeDArchivageHorsBornes() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DureesRetention(LOCATAIRE, Map.of(), Map.of(CategorieRetention.NOTIFICATIONS, 10)));
    }

    @Test
    void doitCalculerLaLimiteDesArchivesEtDireCeQuiEstArchive() {
        // Act
        DureesRetention politique = new DureesRetention(LOCATAIRE, Map.of(CategorieRetention.TRACES_MESSAGES, 30),
                Map.of(CategorieRetention.TRACES_MESSAGES, 90));

        // Assert
        assertThat(politique.limiteArchive(CategorieRetention.TRACES_MESSAGES, MAINTENANT)).contains(Instant.parse("2026-08-14T03:00:00Z"));
        assertThat(politique.limiteArchive(CategorieRetention.NOTIFICATIONS, MAINTENANT)).isEmpty();
        assertThat(politique.archive(CategorieRetention.TRACES_MESSAGES)).isTrue();
        assertThat(politique.archive(CategorieRetention.NOTIFICATIONS)).isFalse();
        assertThat(politique.archive(CategorieRetention.SEJOURS_CLOS)).isTrue();
    }

    @Test
    void doitDemanderPuisApprouverUneDispositionClinique() {
        // Arrange
        Disposition disposition = Disposition.demander(demande(CategorieRetention.SEJOURS_CLOS));

        // Act
        disposition.approuver(new Disposition.Approbation(new Acteur("archiviste-2"), MAINTENANT, 12));

        // Assert
        assertThat(disposition.approbation()).get().extracting(Disposition.Approbation::volume).isEqualTo(12);
    }

    @Test
    void doitRefuserLaDispositionDUneCategorieNonProtegee() {
        // Arrange
        Disposition.Demande demande = demande(CategorieRetention.NOTIFICATIONS);

        // Act & Assert
        assertThatExceptionOfType(DispositionRefusee.class).isThrownBy(() -> Disposition.demander(demande))
                .extracting(DispositionRefusee::code).isEqualTo(DispositionRefusee.NON_REQUISE);
    }

    @Test
    void doitRefuserLApprobationParLeDemandeur() {
        // Arrange
        Disposition disposition = Disposition.demander(demande(CategorieRetention.SEJOURS_CLOS));

        // Act & Assert
        assertThatExceptionOfType(DispositionRefusee.class).isThrownBy(() -> disposition.exigerApprobationPar(DEMANDEUR))
                .extracting(DispositionRefusee::code).isEqualTo(DispositionRefusee.MEME_PERSONNE);
    }

    @Test
    void doitRefuserUneSecondeApprobation() {
        // Arrange
        Disposition disposition = new Disposition(demande(CategorieRetention.SEJOURS_CLOS),
                Optional.of(new Disposition.Approbation(new Acteur("archiviste-2"), MAINTENANT, 1)));

        // Act & Assert
        assertThatExceptionOfType(DispositionDejaApprouvee.class).isThrownBy(() -> disposition.exigerApprobationPar(new Acteur("tiers")));
    }

    static Stream<Arguments> incompletes() {
        return Stream.of(
                Arguments.of("demande sans catégorie", (Runnable) () -> new Disposition.Demande(new DispositionId(UUID.randomUUID()), LOCATAIRE,
                        null, DEMANDEUR, MAINTENANT)),
                Arguments.of("approbation sans approbateur", (Runnable) () -> new Disposition.Approbation(null, MAINTENANT, 1)),
                Arguments.of("disposition sans approbation", (Runnable) () -> new Disposition(demande(CategorieRetention.SEJOURS_CLOS), null)),
                Arguments.of("identifiant absent", (Runnable) () -> new DispositionId(null)),
                Arguments.of("origine sans acteur", (Runnable) () -> new OrigineOperation(OperationConservation.ARCHIVAGE, null)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("incompletes")
    void doitRefuserUneValeurIncomplete(String cas, Runnable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction::run);
    }

    static Stream<Arguments> exceptions() {
        return Stream.of(Arguments.of(new DispositionIntrouvable(), "retention.disposition.introuvable"),
                Arguments.of(new DispositionDejaApprouvee(), "retention.disposition.deja-approuvee"),
                Arguments.of(new DocumentArchiveIntrouvable(), "retention.archive.introuvable"));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("exceptions")
    void doitPorterUnCodeStable(ExceptionMetier exception, String code) {
        // Act
        String porte = exception.code();

        // Assert
        assertThat(porte).isEqualTo(code);
    }
}
