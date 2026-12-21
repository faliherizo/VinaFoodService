package ca.vinaitsolution.vinafoodservice.support;

import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Deux écritures vraiment simultanées : la première reste dans sa transaction ouverte pendant que la seconde part ailleurs ; celle-ci
 * doit attendre, puis constater ce que la première a validé.
 */
public final class DeuxTransactions {

    private static final long ATTENTE_MILLISECONDES = 500;
    private static final long DELAI_SECONDES = 60;

    private DeuxTransactions() {
    }

    /** Rend l'issue de la seconde, encore à lire : elle peut être un refus. */
    public static <T> CompletableFuture<T> simultanees(TransactionTemplate transaction, Runnable premiere, Supplier<T> seconde) {
        return transaction.execute(statut -> {
            premiere.run();
            CompletableFuture<T> enAttente = CompletableFuture.supplyAsync(seconde);
            assertThatExceptionOfType(TimeoutException.class)
                    .isThrownBy(() -> enAttente.get(ATTENTE_MILLISECONDES, TimeUnit.MILLISECONDS));
            return enAttente;
        }).orTimeout(DELAI_SECONDES, TimeUnit.SECONDS);
    }
}
