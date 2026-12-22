package ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.dialecte.postgresql.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.DiffusionEntreInstances;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.DiffusionEntreInstancesContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Recepteurs;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static ca.vinaitsolution.vinafoodservice.support.Recepteurs.attendre;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@code LISTEN} / {@code NOTIFY} de PostgreSQL (ADR 0194) : contrat du port, chaque instance de l'essai tenant sa propre connexion
 * d'écoute sur la même base (deux instances de l'API) ; puis le rétablissement de l'écoute après la perte de sa connexion, et l'arrêt
 * qui rend une connexion qui n'écoute plus rien.
 */
class DiffusionEntreInstancesPostgresqlAdaptateurTest extends IntegrationPostgres implements DiffusionEntreInstancesContrat {

    private static final Duration ATTENTE = Duration.ofMillis(50);
    private static final Duration SONDE = Duration.ofSeconds(30);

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
        return instance(source, new HorlogeCommune());
    }

    private DiffusionEntreInstancesPostgresqlAdaptateur instance(DataSource sienne, Horloge horloge) {
        DiffusionEntreInstancesPostgresqlAdaptateur instance = new DiffusionEntreInstancesPostgresqlAdaptateur(jdbc, sienne, horloge,
                new DiffusionEntreInstancesPostgresqlAdaptateur.Reglages(ATTENTE, ATTENTE.multipliedBy(4), SONDE));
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

    @Test
    void doitRetablirLEcouteQuandLaSondeTrouveLaConnexionInjoignable() {
        // Arrange
        SourceSondee sondee = new SourceSondee(source);
        HorlogeCommune horloge = new HorlogeCommune();
        Recepteurs.Memoire recepteur = ecoute(instance(sondee.source(), horloge), canal());
        sondee.rendreInjoignables();

        // Act
        horloge.avancer(SONDE);

        // Assert
        assertThat(attendre(() -> recepteur.reprises.get() == 2)).isTrue();
        assertThat(sondee.coupees).hasValue(1);
    }

    @Test
    void doitGarderLEcouteQuandLaSondeTrouveLaConnexionJoignable() {
        // Arrange
        SourceSondee sondee = new SourceSondee(source);
        HorlogeCommune horloge = new HorlogeCommune();
        Recepteurs.Memoire recepteur = ecoute(instance(sondee.source(), horloge), canal());

        // Act
        horloge.avancer(SONDE);

        // Assert
        assertThat(attendre(() -> sondee.sondes.get() > 0)).isTrue();
        Recepteurs.patienter();
        assertThat(recepteur.reprises).hasValue(1);
        assertThat(sondee.coupees).hasValue(0);
    }

    /** Horloge partagée entre le fil de l'essai et celui de l'écoute. */
    private static final class HorlogeCommune implements Horloge {

        private final AtomicReference<Instant> instant = new AtomicReference<>(Instant.parse("2026-12-22T15:00:00Z"));

        @Override
        public Instant maintenant() {
            return instant.get();
        }

        @Override
        public LocalDate aujourdhui() {
            return LocalDate.ofInstant(instant.get(), ZoneOffset.UTC);
        }

        void avancer(Duration duree) {
            instant.updateAndGet(courant -> courant.plus(duree));
        }
    }

    /**
     * Source dont les connexions comptent leurs sondes ({@code isValid}) et leurs coupures ({@code abort}) ; celles déjà prêtées
     * peuvent être déclarées injoignables, comme après une bascule de la base : leur sonde échoue, sans autre effet.
     */
    private static final class SourceSondee {

        private final DataSource reelle;
        private final Set<Connection> pretees = ConcurrentHashMap.newKeySet();
        private final Set<Connection> injoignables = ConcurrentHashMap.newKeySet();
        private final AtomicInteger sondes = new AtomicInteger();
        private final AtomicInteger coupees = new AtomicInteger();

        SourceSondee(DataSource reelle) {
            this.reelle = reelle;
        }

        DataSource source() {
            return (DataSource) Proxy.newProxyInstance(DataSource.class.getClassLoader(), new Class<?>[] {DataSource.class},
                    (mandataire, methode, arguments) -> "getConnection".equals(methode.getName())
                            ? connexion((Connection) deleguer(reelle, methode, arguments)) : deleguer(reelle, methode, arguments));
        }

        void rendreInjoignables() {
            injoignables.addAll(pretees);
        }

        private Connection connexion(Connection reelleConnexion) {
            AtomicReference<Connection> soi = new AtomicReference<>();
            InvocationHandler gestion = (mandataire, methode, arguments) -> switch (methode.getName()) {
                case "isValid" -> {
                    sondes.incrementAndGet();
                    yield !injoignables.contains(soi.get()) && (boolean) deleguer(reelleConnexion, methode, arguments);
                }
                case "abort" -> {
                    coupees.incrementAndGet();
                    yield deleguer(reelleConnexion, methode, arguments);
                }
                default -> deleguer(reelleConnexion, methode, arguments);
            };
            Connection mandataire = (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[] {Connection.class}, gestion);
            soi.set(mandataire);
            pretees.add(mandataire);
            return mandataire;
        }

        private static Object deleguer(Object cible, Method methode, Object[] arguments) throws Throwable {
            try {
                return methode.invoke(cible, arguments);
            } catch (InvocationTargetException echec) {
                throw echec.getCause();
            }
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
