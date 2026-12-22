package ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.dialecte.postgresql.adaptateur.DiffusionEntreInstancesPostgresqlAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Recepteurs;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.support.Recepteurs.attendre;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@code LISTEN} / {@code NOTIFY} de PostgreSQL (ADR 0194) : contrat du port, chaque instance de l'essai tenant sa propre connexion
 * d'écoute sur la même base (deux instances de l'API) ; puis le rétablissement de l'écoute après la perte de sa connexion, et l'arrêt
 * qui rend une connexion qui n'écoute plus rien.
 */
class DiffusionEntreInstancesPostgresqlAdaptateurTest extends IntegrationPostgres implements DiffusionEntreInstancesContrat {

    private static final Duration ATTENTE = Duration.ofMillis(50);

    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private DataSource source;
    @Autowired
    private TransactionTemplate transaction;
    private final List<DiffusionEntreInstancesPostgresqlAdaptateur> instances = new ArrayList<>();

    @AfterEach
    void arreterLesInstances() {
        instances.forEach(DiffusionEntreInstancesPostgresqlAdaptateur::close);
    }

    @Override
    public DiffusionEntreInstances instance() {
        DiffusionEntreInstancesPostgresqlAdaptateur instance = new DiffusionEntreInstancesPostgresqlAdaptateur(jdbc, source, ATTENTE,
                ATTENTE.multipliedBy(4));
        instances.add(instance);
        return instance;
    }

    @Override
    public TransactionTemplate transaction() {
        return transaction;
    }

    @Test
    void doitPrevenirLeRecepteurQuandLEcouteEstRetablieApresLaPerteDeSaConnexion() {
        // Arrange
        String canal = canal();
        Recepteurs.Memoire recepteur = ecoute(instance(), canal);

        // Act
        long coupees = couperLEcoute(canal);

        // Assert
        assertThat(coupees).isEqualTo(1);
        assertThat(attendre(() -> recepteur.reprises.get() == 2)).isTrue();
    }

    @Test
    void doitLivrerDeNouveauApresLeRetablissementDeLEcoute() {
        // Arrange
        String canal = canal();
        Recepteurs.Memoire recepteur = ecoute(instance(), canal);
        couperLEcoute(canal);
        attendre(() -> recepteur.reprises.get() == 2);

        // Act
        instance().publier(canal, "après la reprise");

        // Assert
        assertThat(attendre(() -> recepteur.messages.equals(List.of("après la reprise")))).isTrue();
    }

    @Test
    void doitRendreAuPoolUneConnexionQuiNEcoutePlusRien() {
        // Arrange
        String canal = canal();
        DiffusionEntreInstancesPostgresqlAdaptateur instance = (DiffusionEntreInstancesPostgresqlAdaptateur) instance();
        ecoute(instance, canal);

        // Act
        instance.close();

        // Assert
        assertThat(attendre(() -> ecoutantes(canal) == 0)).isTrue();
    }

    @Test
    void doitNeRienEcouterUneFoisFerme() {
        // Arrange
        DiffusionEntreInstancesPostgresqlAdaptateur instance = (DiffusionEntreInstancesPostgresqlAdaptateur) instance();
        instance.close();
        Recepteurs.Memoire recepteur = new Recepteurs.Memoire();

        // Act
        instance.ecouter(canal(), recepteur);

        // Assert
        Recepteurs.patienter();
        assertThat(recepteur.reprises).hasValue(0);
    }

    @Test
    void doitPrevenirLesAutresRecepteursQuandUneRepriseEchoue() {
        // Arrange
        String canal = canal();
        DiffusionEntreInstances ecoutante = instance();
        ecoutante.ecouter(canal, new RepriseEnEchec());
        Recepteurs.Memoire temoin = ecoute(ecoutante, canal);

        // Act
        instance().publier(canal, "après la reprise en échec");

        // Assert
        assertThat(attendre(() -> temoin.messages.equals(List.of("après la reprise en échec")))).isTrue();
    }

    /** Récepteur dont la reprise échoue : l'écoute continue pour les autres. */
    private static final class RepriseEnEchec implements DiffusionEntreInstances.Recepteur {

        @Override
        public void recevoir(String message) {
            // rien à faire
        }

        @Override
        public void reprendre() {
            throw new IllegalStateException("reprise d'essai en échec");
        }
    }

    private static String canal() {
        return "essai_" + UUID.randomUUID().toString().replace("-", "");
    }

    private static Recepteurs.Memoire ecoute(DiffusionEntreInstances instance, String canal) {
        Recepteurs.Memoire recepteur = new Recepteurs.Memoire();
        instance.ecouter(canal, recepteur);
        attendre(() -> recepteur.reprises.get() == 1);
        return recepteur;
    }

    /** Termine, par le propriétaire, la session dont la dernière instruction est l'écoute de ce canal. */
    private static long couperLEcoute(String canal) {
        return proprietaire().sql("SELECT count(pg_terminate_backend(pid)) FROM pg_stat_activity WHERE query = :ecoute")
                .param("ecoute", "LISTEN " + canal).query(Long.class).single();
    }

    private static long ecoutantes(String canal) {
        return proprietaire().sql("SELECT count(*) FROM pg_stat_activity WHERE query = :ecoute").param("ecoute", "LISTEN " + canal)
                .query(Long.class).single();
    }
}
