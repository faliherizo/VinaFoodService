package ca.vinaitsolution.vinafoodservice.support;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.DiffusionEntreInstances;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/**
 * Outils des essais de diffusion et de flux (VF-77) : récepteur qui mémorise ce qu'il reçoit, et attente bornée d'une condition
 * (les livraisons arrivent sur un autre fil).
 */
public final class Recepteurs {

    /** Délai au-delà duquel une livraison attendue est jugée manquante. */
    public static final Duration DELAI = Duration.ofSeconds(10);
    /** Fenêtre pendant laquelle rien ne doit arriver. */
    public static final Duration SILENCE = Duration.ofMillis(700);

    private Recepteurs() {
    }

    /** Récepteur de diffusion qui mémorise messages et reprises ; peut échouer à chaque message. */
    public static final class Memoire implements DiffusionEntreInstances.Recepteur {

        public final List<String> messages = new CopyOnWriteArrayList<>();
        public final AtomicInteger reprises = new AtomicInteger();
        private final boolean enEchec;

        public Memoire() {
            this(false);
        }

        public Memoire(boolean enEchec) {
            this.enEchec = enEchec;
        }

        @Override
        public void recevoir(String message) {
            messages.add(message);
            if (enEchec) {
                throw new IllegalStateException("récepteur d'essai en échec");
            }
        }

        @Override
        public void reprendre() {
            reprises.incrementAndGet();
        }
    }

    /** Attend la condition au plus {@link #DELAI} ; rend sa dernière valeur. */
    public static boolean attendre(BooleanSupplier condition) {
        return attendre(condition, DELAI);
    }

    /** Attend la condition au plus {@code delai} ; rend sa dernière valeur. */
    public static boolean attendre(BooleanSupplier condition, Duration delai) {
        long limite = System.nanoTime() + delai.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > limite) {
                return false;
            }
            try {
                Thread.sleep(20);
            } catch (InterruptedException interruption) {
                Thread.currentThread().interrupt();
                return condition.getAsBoolean();
            }
        }
        return true;
    }

    /** Laisse passer la fenêtre de silence, pour constater ensuite que rien n'est arrivé. */
    public static void patienter() {
        attendre(() -> false, SILENCE);
    }
}
