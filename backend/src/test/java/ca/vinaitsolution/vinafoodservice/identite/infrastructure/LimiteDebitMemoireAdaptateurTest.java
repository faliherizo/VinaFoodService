package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.doublure.LimiteDebitContrat;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.debit.adaptateur.LimiteDebitMemoireAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.debit.adaptateur.LimiteDebitMemoireAdaptateur.Quota;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Fenêtre glissante par clé (API4:2023) : quota par portée, délai avant reprise, mémoire à plafond dur même sous un balayage de clés
 * actives, aucun sous-comptage en concurrence, horloge injectée. Exécute aussi la suite de contrat du port.
 */
class LimiteDebitMemoireAdaptateurTest implements LimiteDebitContrat {

    private static final CleDebit ORIGINE = new CleDebit(CleDebit.Portee.ORIGINE, "203.0.113.7");
    private static final int PLAFOND = 100;

    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-11-27T15:00:00Z"));
    private final LimiteDebitMemoireAdaptateur limite = new LimiteDebitMemoireAdaptateur(
            Arrays.stream(CleDebit.Portee.values()).collect(Collectors.toMap(portee -> portee,
                    portee -> new Quota(MAXIMUM_DU_CONTRAT, Duration.ofMinutes(1)))), horloge, PLAFOND);

    /** Fils des demandes concurrentes, créés à la demande et fermés après chaque essai. */
    private final ExecutorService fils = Executors.newFixedThreadPool(16);

    @AfterEach
    void fermer() {
        fils.close();
    }

    @Override
    public LimiteDebit limite() {
        return limite;
    }

    private void solliciterDesClesActives(int nombre) {
        for (int rang = 0; rang < nombre; rang++) {
            limite.consommer(new CleDebit(CleDebit.Portee.ORGANISATION, "org-" + rang));
        }
    }

    @Test
    void doitAnnoncerLaRepriseQuandLaFenetreGlissera() {
        // Arrange
        limite.consommer(ORIGINE);
        horloge.avancer(Duration.ofSeconds(20));
        limite.consommer(ORIGINE);
        limite.consommer(ORIGINE);

        // Act
        Optional<Duration> attente = limite.consommer(ORIGINE);

        // Assert
        assertThat(attente).contains(Duration.ofSeconds(40));
    }

    @Test
    void doitRendreLeQuotaQuandLaFenetreGlisse() {
        // Arrange
        limite.consommer(ORIGINE);
        limite.consommer(ORIGINE);
        limite.consommer(ORIGINE);
        horloge.avancer(Duration.ofMinutes(1));

        // Act
        Optional<Duration> attente = limite.consommer(ORIGINE);

        // Assert
        assertThat(attente).isEmpty();
    }

    @Test
    void doitBornerLaMemoireSousUnBalayageDeClesActives() {
        // Arrange
        solliciterDesClesActives(10 * PLAFOND);

        // Act
        int suivies = limite.clesSuivies();

        // Assert
        assertThat(suivies).isLessThanOrEqualTo(PLAFOND);
    }

    @Test
    void doitEvincerLaCleLaMoinsRecemmentSollicitee() {
        // Arrange
        limite.consommer(ORIGINE);
        limite.consommer(ORIGINE);
        limite.consommer(ORIGINE);
        solliciterDesClesActives(PLAFOND);

        // Act
        Optional<Duration> apresEviction = limite.consommer(ORIGINE);

        // Assert
        assertThat(apresEviction).isEmpty();
    }

    @Test
    void doitNeJamaisSousCompterDesDemandesConcurrentes() throws InterruptedException {
        // Arrange
        List<Callable<Boolean>> demandes = java.util.Collections.nCopies(64, () -> limite.consommer(ORIGINE).isEmpty());

        // Act
        List<Future<Boolean>> issues = fils.invokeAll(demandes);

        // Assert
        assertThat(issues.stream().filter(LimiteDebitMemoireAdaptateurTest::estPermise).count()).isEqualTo(MAXIMUM_DU_CONTRAT);
    }

    private static boolean estPermise(Future<Boolean> issue) {
        try {
            return issue.get();
        } catch (Exception echec) {
            throw new IllegalStateException(echec);
        }
    }

    @ParameterizedTest
    @CsvSource({"0, PT1M", "2, PT0S", "2, -PT1S"})
    void doitRefuserUnQuotaInvalide(int maximum, Duration fenetre) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Quota(maximum, fenetre));
    }

    @Test
    void doitUtiliserLePlafondParDefautDeLaProduction() {
        // Act
        LimiteDebitMemoireAdaptateur production = new LimiteDebitMemoireAdaptateur(Map.of(CleDebit.Portee.ORIGINE,
                new Quota(1, Duration.ofMinutes(1))), horloge);

        // Assert
        assertThat(production.consommer(ORIGINE)).isEmpty();
        assertThat(LimiteDebitMemoireAdaptateur.CLES_MAXIMUM).isEqualTo(100_000);
    }
}
