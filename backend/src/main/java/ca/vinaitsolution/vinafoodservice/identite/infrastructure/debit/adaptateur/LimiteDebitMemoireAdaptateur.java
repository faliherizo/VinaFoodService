package ca.vinaitsolution.vinafoodservice.identite.infrastructure.debit.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Fenêtre glissante en mémoire, propre à chaque instance de l'API (la règle du pare-feu applicatif borne l'ensemble).
 * <ul>
 *   <li>Mémoire à plafond dur : au plus {@code plafond} clés, la moins récemment sollicitée cédant sa place (ordre d'accès
 *   d'une {@link LinkedHashMap}, éviction en O(1) à chaque insertion) ; chaque clé garde au plus {@code maximum} instants.</li>
 *   <li>Aucun balayage : une file n'est purgée que lorsqu'on la consulte ; une clé inactive finit évincée par les plus récentes.</li>
 *   <li>Aucun sous-comptage : lecture, décision et ajout se font sous un même verrou.</li>
 * </ul>
 * Une structure de la bibliothèque standard plutôt que Caffeine : aucune dépendance de plus (construction hors ligne, chaîne
 * d'approvisionnement) pour une carte que ces routes sollicitent peu ; sous un balayage, la clé évincée est la plus ancienne, donc le
 * plus souvent celle d'un balayeur.
 */
public class LimiteDebitMemoireAdaptateur implements LimiteDebit {

    public static final int CLES_MAXIMUM = 100_000;

    private final Map<CleDebit.Portee, Quota> quotas;
    private final Horloge horloge;
    private final Map<CleDebit, Deque<Instant>> demandes;
    private final ReentrantLock verrou = new ReentrantLock();

    /** Nombre de demandes permises dans la fenêtre. */
    public record Quota(int maximum, Duration fenetre) {

        public Quota {
            Objects.requireNonNull(fenetre, "fenetre");
            if (maximum < 1 || fenetre.isNegative() || fenetre.isZero()) {
                throw new IllegalArgumentException("quota invalide");
            }
        }
    }

    public LimiteDebitMemoireAdaptateur(Map<CleDebit.Portee, Quota> quotas, Horloge horloge) {
        this(quotas, horloge, CLES_MAXIMUM);
    }

    public LimiteDebitMemoireAdaptateur(Map<CleDebit.Portee, Quota> quotas, Horloge horloge, int plafond) {
        this.quotas = Map.copyOf(quotas);
        this.horloge = Objects.requireNonNull(horloge, "horloge");
        this.demandes = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<CleDebit, Deque<Instant>> plusAncienne) {
                return size() > plafond;
            }
        };
    }

    @Override
    public Optional<Duration> consommer(CleDebit cle) {
        Quota quota = Objects.requireNonNull(quotas.get(cle.portee()), "quota absent");
        Instant maintenant = horloge.maintenant();
        verrou.lock();
        try {
            Deque<Instant> recentes = demandes.computeIfAbsent(cle, inconnue -> new ArrayDeque<>());
            retirerLesPerimees(recentes, maintenant.minus(quota.fenetre()));
            if (recentes.size() >= quota.maximum()) {
                return Optional.of(Duration.between(maintenant, recentes.peekFirst().plus(quota.fenetre())));
            }
            recentes.addLast(maintenant);
            return Optional.empty();
        } finally {
            verrou.unlock();
        }
    }

    /** Nombre de clés suivies : jamais au-delà du plafond, même sous un balayage d'origines ou d'organisations actives. */
    public int clesSuivies() {
        verrou.lock();
        try {
            return demandes.size();
        } finally {
            verrou.unlock();
        }
    }

    private static void retirerLesPerimees(Deque<Instant> recentes, Instant limite) {
        while (!recentes.isEmpty() && !recentes.peekFirst().isAfter(limite)) {
            recentes.pollFirst();
        }
    }
}
