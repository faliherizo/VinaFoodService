package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Contrat du verrou applicatif, à exécuter contre l'adaptateur de chaque SGBD (ADR 0189). */
public interface VerrouTransactionnelContrat {

    Duration COURTE = Duration.ofMillis(100);
    int DELAI_SECONDES = 20;

    VerrouTransactionnel verrou();

    TransactionTemplate transaction();

    @Test
    default void doitRefuserLaCleTenueParUneAutreTransactionPasseLAttente() throws Exception {
        // Arrange
        CleVerrou cle = cle();
        Detention detention = Detention.commencer(this, cle, () -> { });

        // Act
        Throwable refus = catchThrowable(() -> prendre(cle, COURTE));

        // Assert
        assertThat(refus).isInstanceOf(VerrouIndisponible.class).hasMessageContaining(cle.valeur());
        detention.finir();
    }

    @Test
    default void doitAttendreLaFinDeLaTransactionQuiTientLaCle() throws Exception {
        // Arrange
        CleVerrou cle = cle();
        List<String> ordre = new CopyOnWriteArrayList<>();
        Detention detention = Detention.commencer(this, cle, () -> ordre.add("premier"));
        CompletableFuture<Void> second = CompletableFuture.runAsync(() -> transaction().executeWithoutResult(statut -> {
            verrou().prendre(cle);
            ordre.add("second");
        }));

        // Act
        detention.finir();

        // Assert
        second.get(DELAI_SECONDES, TimeUnit.SECONDS);
        assertThat(ordre).containsExactly("premier", "second");
    }

    @Test
    default void doitLibererLaCleQuandLaTransactionEstAnnulee() {
        // Arrange
        CleVerrou cle = cle();
        transaction().executeWithoutResult(statut -> {
            verrou().prendre(cle);
            statut.setRollbackOnly();
        });

        // Act
        Throwable refus = catchThrowable(() -> prendre(cle, COURTE));

        // Assert
        assertThat(refus).isNull();
    }

    @Test
    default void doitLaisserPasserUneAutreCle() throws Exception {
        // Arrange
        Detention detention = Detention.commencer(this, cle(), () -> { });

        // Act
        Throwable refus = catchThrowable(() -> prendre(cle(), COURTE));

        // Assert
        assertThat(refus).isNull();
        detention.finir();
    }

    @Test
    default void doitReprendreSaPropreCleSansSeBloquer() {
        // Arrange
        CleVerrou cle = cle();

        // Act
        Throwable refus = catchThrowable(() -> transaction().executeWithoutResult(statut -> {
            verrou().prendre(cle, COURTE);
            verrou().prendre(cle, COURTE);
        }));

        // Assert
        assertThat(refus).isNull();
    }

    @Test
    default void doitExigerUneAttenteDAuMoinsUneMilliseconde() {
        // Arrange
        CleVerrou cle = cle();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> prendre(cle, Duration.ZERO));
    }

    @Test
    default void doitExigerUneTransaction() {
        // Arrange
        CleVerrou cle = cle();

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> verrou().prendre(cle));
    }

    @Test
    default void doitExigerUneTransactionPourUneAttenteBornee() {
        // Arrange
        CleVerrou cle = cle();

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> verrou().prendre(cle, COURTE));
    }

    private void prendre(CleVerrou cle, Duration attente) {
        transaction().executeWithoutResult(statut -> verrou().prendre(cle, attente));
    }

    private static CleVerrou cle() {
        return CleVerrou.duTenant("essai", new LocataireId(UUID.randomUUID()));
    }

    /** Transaction concurrente qui tient une clé jusqu'à {@link #finir()} ; {@code avantLaFin} s'exécute encore sous le verrou. */
    record Detention(CountDownLatch fin, CompletableFuture<Void> tache) {

        static Detention commencer(VerrouTransactionnelContrat contrat, CleVerrou cle, Runnable avantLaFin) throws InterruptedException {
            CountDownLatch tenue = new CountDownLatch(1);
            CountDownLatch fin = new CountDownLatch(1);
            CompletableFuture<Void> tache = CompletableFuture.runAsync(() -> contrat.transaction().executeWithoutResult(statut -> {
                contrat.verrou().prendre(cle);
                tenue.countDown();
                attendre(fin);
                avantLaFin.run();
            }));
            assertThat(tenue.await(DELAI_SECONDES, TimeUnit.SECONDS)).isTrue();
            return new Detention(fin, tache);
        }

        void finir() throws Exception {
            fin.countDown();
            tache.get(DELAI_SECONDES, TimeUnit.SECONDS);
        }

        private static void attendre(CountDownLatch signal) {
            try {
                signal.await(DELAI_SECONDES, TimeUnit.SECONDS);
            } catch (InterruptedException interruption) {
                throw new IllegalStateException(interruption);
            }
        }
    }
}
