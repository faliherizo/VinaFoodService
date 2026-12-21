package ca.vinaitsolution.vinafoodservice.support;

import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Deux écritures qui se disputent la même ligne, dans un ordre certain : la première est jouée sans être validée, la seconde est lancée
 * ailleurs et doit attendre, puis la première est validée.
 */
public final class Simultaneite {

    private static final int DELAI_SECONDES = 60;
    private static final int ATTENTE_MILLISECONDES = 500;

    private Simultaneite() {
    }

    /** Résultat de chaque écriture. */
    public record Issues<T>(T premiere, T seconde) {
    }

    private record EnCours<T>(T premiere, CompletableFuture<T> seconde) {
    }

    public static <T> Issues<T> jouer(TransactionTemplate transaction, Supplier<T> premiere, Supplier<T> seconde) {
        EnCours<T> enCours = transaction.execute(statut -> {
            T resultat = premiere.get();
            CompletableFuture<T> autre = CompletableFuture.supplyAsync(seconde);
            assertThatExceptionOfType(TimeoutException.class)
                    .isThrownBy(() -> autre.get(ATTENTE_MILLISECONDES, TimeUnit.MILLISECONDS));
            return new EnCours<>(resultat, autre);
        });
        return new Issues<>(enCours.premiere(), enCours.seconde().orTimeout(DELAI_SECONDES, TimeUnit.SECONDS).join());
    }
}
