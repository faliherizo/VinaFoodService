package ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.dialecte.postgresql.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.DiffusionEntreInstances;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.dialecte.DialectePostgresql;
import org.postgresql.PGConnection;
import org.postgresql.PGNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * {@code LISTEN} / {@code NOTIFY} de PostgreSQL (ADR 0194). {@code pg_notify} s'exécute sur la connexion de la transaction en cours :
 * la base ne livre la notification qu'à la validation. L'écoute tient une connexion dédiée, prise au pool, sur un fil propre qui
 * attend les notifications par tranches de {@value #TRANCHE_MS} ms ; si la connexion tombe, elle est rétablie après une attente qui
 * double à chaque échec, puis chaque récepteur est prévenu ({@code reprendre}). Une connexion à demi ouverte (bascule de la base,
 * NAT, pare-feu) ne lève rien en attendant : elle est sondée ({@code isValid}) à chaque {@link Reglages#sonde()}, mesurée par
 * l'horloge injectée, et une sonde en échec déclenche le même rétablissement. À l'arrêt, la connexion cesse d'écouter
 * ({@code UNLISTEN *}) avant de retourner au pool. Le nom du canal, qui ne peut pas être un paramètre
 * de {@code LISTEN}, est contrôlé par {@link DiffusionEntreInstances#CANAL} avant d'être écrit dans l'instruction.
 */
@DialectePostgresql
public class DiffusionEntreInstancesPostgresqlAdaptateur implements DiffusionEntreInstances, AutoCloseable {

    static final int TRANCHE_MS = 250;
    private static final Logger JOURNAL = LoggerFactory.getLogger(DiffusionEntreInstancesPostgresqlAdaptateur.class);
    /** Délai accordé à la sonde de la connexion d'écoute, en secondes. */
    static final int DELAI_SONDE_S = 5;
    private static final Duration FIN_DU_FIL = Duration.ofSeconds(2);
    private static final PGNotification[] AUCUNE = {};

    private final JdbcClient jdbc;
    private final DataSource source;
    private final Horloge horloge;
    private final Reglages reglages;
    private final Map<String, List<Recepteur>> recepteurs = new ConcurrentHashMap<>();
    /** Canaux dont l'écoute est effective sur la connexion courante, et récepteurs prévenus de cette écoute. */
    private final Set<String> ecoutes = ConcurrentHashMap.newKeySet();
    private final Set<Recepteur> prevenus = ConcurrentHashMap.newKeySet();
    private final Object demarrage = new Object();
    private volatile boolean ouvert = true;
    private Thread fil;

    /**
     * Attentes du rétablissement (la première, puis doublée jusqu'à la plus longue) et intervalle entre deux sondes de la connexion
     * d'écoute.
     */
    public record Reglages(Duration attenteMinimale, Duration attenteMaximale, Duration sonde) {

        /** Rétablissement après 1 s puis jusqu'à 30 s ; sonde toutes les 30 s. */
        public static final Reglages PAR_DEFAUT = new Reglages(Duration.ofSeconds(1), Duration.ofSeconds(30), Duration.ofSeconds(30));
    }

    @Autowired
    public DiffusionEntreInstancesPostgresqlAdaptateur(JdbcClient jdbc, DataSource source, Horloge horloge) {
        this(jdbc, source, horloge, Reglages.PAR_DEFAUT);
    }

    public DiffusionEntreInstancesPostgresqlAdaptateur(JdbcClient jdbc, DataSource source, Horloge horloge, Reglages reglages) {
        this.jdbc = jdbc;
        this.source = source;
        this.horloge = horloge;
        this.reglages = reglages;
    }

    @Override
    public void publier(String canal, String message) {
        jdbc.sql("SELECT pg_notify(:canal, :message)").param("canal", DiffusionEntreInstances.canal(canal))
                .param("message", DiffusionEntreInstances.message(message)).query().singleRow();
    }

    @Override
    public Ecoute ecouter(String canal, Recepteur recepteur) {
        String nom = DiffusionEntreInstances.canal(canal);
        recepteurs.computeIfAbsent(nom, cle -> new CopyOnWriteArrayList<>()).add(recepteur);
        demarrer();
        return () -> {
            recepteurs.getOrDefault(nom, List.of()).remove(recepteur);
            prevenus.remove(recepteur);
        };
    }

    /** Arrête l'écoute et rend sa connexion au pool (arrêt de l'application). */
    @Override
    public void close() {
        ouvert = false;
        Thread courant;
        synchronized (demarrage) {
            courant = fil;
        }
        if (courant != null) {
            sansInterruption(() -> courant.join(FIN_DU_FIL));
        }
    }

    private void demarrer() {
        synchronized (demarrage) {
            if (fil == null && ouvert) {
                fil = Thread.ofPlatform().name("vinafood-diffusion").daemon().start(this::boucler);
            }
        }
    }

    private void boucler() {
        Duration attente = reglages.attenteMinimale();
        while (ouvert) {
            try (Connection connexion = source.getConnection()) {
                connexion.setAutoCommit(true);
                ecoutes.clear();
                prevenus.clear();
                attente = reglages.attenteMinimale();
                ecouter(connexion, connexion.unwrap(PGConnection.class));
                oublier(connexion);
            } catch (SQLException | RuntimeException echec) {
                if (ouvert) {
                    JOURNAL.warn("Écoute de la diffusion entre instances interrompue ({}) ; nouvel essai dans {}",
                            echec.getClass().getSimpleName(), attente);
                    Duration courante = attente;
                    sansInterruption(() -> Thread.sleep(courante));
                    attente = Collections.min(List.of(attente.multipliedBy(2), reglages.attenteMaximale()));
                }
            }
        }
    }

    private void ecouter(Connection connexion, PGConnection notifications) throws SQLException {
        Instant prochaineSonde = horloge.maintenant().plus(reglages.sonde());
        while (ouvert) {
            inscrireLesNouveauxCanaux(connexion);
            for (PGNotification recue : Objects.requireNonNullElse(notifications.getNotifications(TRANCHE_MS), AUCUNE)) {
                distribuer(recue.getName(), recue.getParameter());
            }
            Instant maintenant = horloge.maintenant();
            if (!maintenant.isBefore(prochaineSonde)) {
                sonder(connexion);
                prochaineSonde = maintenant.plus(reglages.sonde());
            }
        }
    }

    /**
     * Une connexion qui ne répond plus est coupée sans échange avec la base ({@code abort}) : elle ne retourne pas au pool en écoutant
     * encore, et l'écoute est rétablie sur une autre.
     */
    private static void sonder(Connection connexion) throws SQLException {
        if (!connexion.isValid(DELAI_SONDE_S)) {
            connexion.abort(Runnable::run);
            throw new SQLException("Connexion d'écoute injoignable");
        }
    }

    private void inscrireLesNouveauxCanaux(Connection connexion) throws SQLException {
        for (Map.Entry<String, List<Recepteur>> canal : recepteurs.entrySet()) {
            if (ecoutes.add(canal.getKey())) {
                try (Statement instruction = connexion.createStatement()) {
                    instruction.execute("LISTEN " + canal.getKey());
                }
            }
            canal.getValue().stream().filter(prevenus::add).forEach(DiffusionEntreInstancesPostgresqlAdaptateur::reprendre);
        }
    }

    /** La connexion retourne au pool : elle ne doit plus rien écouter, sinon la file des notifications de la base se remplirait. */
    private static void oublier(Connection connexion) throws SQLException {
        try (Statement instruction = connexion.createStatement()) {
            instruction.execute("UNLISTEN *");
        }
    }

    private void distribuer(String canal, String message) {
        recepteurs.getOrDefault(canal, List.of()).forEach(recepteur -> {
            try {
                recepteur.recevoir(message);
            } catch (RuntimeException echec) {
                JOURNAL.warn("Récepteur de la diffusion en échec ({})", echec.getClass().getSimpleName());
            }
        });
    }

    private static void reprendre(Recepteur recepteur) {
        try {
            recepteur.reprendre();
        } catch (RuntimeException echec) {
            JOURNAL.warn("Reprise d'un récepteur de la diffusion en échec ({})", echec.getClass().getSimpleName());
        }
    }

    /** Attente interrompue : l'interruption est rendue au fil, qui s'arrête à son prochain contrôle. */
    private static void sansInterruption(Attente attente) {
        try {
            attente.attendre();
        } catch (InterruptedException interruption) {
            Thread.currentThread().interrupt();
        }
    }

    @FunctionalInterface
    private interface Attente {
        void attendre() throws InterruptedException;
    }
}
