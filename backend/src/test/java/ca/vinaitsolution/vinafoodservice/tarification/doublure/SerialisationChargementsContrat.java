package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.SerialisationChargements;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ChargementEnCours;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Contrat du verrou des chargements (VF-03c), exécuté contre la doublure et contre PostgreSQL (LSP) : résultat rendu, exception
 * propagée et verrou libéré, même couple sérialisé, couples distincts sans attente, attente bornée.
 */
public interface SerialisationChargementsContrat {

    Duration COURTE = Duration.ofMillis(300);
    long DELAI_SECONDES = 10;

    /** Verrou dont l'attente est bornée au délai donné. */
    SerialisationChargements serialisation(Duration attente);

    /** Un tenant connu du port (inscrit en base pour PostgreSQL). */
    LocataireId locataire();

    @Test
    default void doitRendreLeResultatDuTraitement() {
        // Arrange
        SerialisationChargements verrou = serialisation(COURTE);

        // Act
        String resultat = verrou.sousVerrou(locataire(), fournisseur(), () -> "liste ajoutée");

        // Assert
        assertThat(resultat).isEqualTo("liste ajoutée");
    }

    @Test
    default void doitPropagerLExceptionDuTraitement() {
        // Arrange
        SerialisationChargements verrou = serialisation(COURTE);
        IllegalStateException echec = new IllegalStateException("contrôle interrompu");

        // Act
        Throwable leve = catchThrowable(() -> verrou.sousVerrou(locataire(), fournisseur(), () -> {
            throw echec;
        }));

        // Assert
        assertThat(leve).isSameAs(echec);
    }

    @Test
    default void doitLibererLeVerrouApresUneException() {
        // Arrange
        SerialisationChargements verrou = serialisation(COURTE);
        LocataireId locataire = locataire();
        FournisseurId fournisseur = fournisseur();
        catchThrowable(() -> verrou.sousVerrou(locataire, fournisseur, () -> {
            throw new IllegalStateException("annulé");
        }));

        // Act
        Integer resultat = verrou.sousVerrou(locataire, fournisseur, () -> 2);

        // Assert
        assertThat(resultat).isEqualTo(2);
    }

    @Test
    default void doitFaireAttendreLeSecondChargementDuMemeFournisseur() throws Exception {
        // Arrange
        SerialisationChargements verrou = serialisation(Duration.ofSeconds(DELAI_SECONDES));
        LocataireId locataire = locataire();
        FournisseurId fournisseur = fournisseur();
        CountDownLatch premierEntre = new CountDownLatch(1);
        CountDownLatch premierLibere = new CountDownLatch(1);
        CountDownLatch secondEntre = new CountDownLatch(1);
        CompletableFuture<Boolean> premier = CompletableFuture.supplyAsync(() -> verrou.sousVerrou(locataire, fournisseur, () -> {
            premierEntre.countDown();
            return attendre(premierLibere);
        }));
        premierEntre.await(DELAI_SECONDES, TimeUnit.SECONDS);
        CompletableFuture<Boolean> second = CompletableFuture.supplyAsync(() -> verrou.sousVerrou(locataire, fournisseur, () -> {
            secondEntre.countDown();
            return true;
        }));
        boolean entreAvantLaLiberation = secondEntre.await(COURTE.toMillis(), TimeUnit.MILLISECONDS);

        // Act
        premierLibere.countDown();

        // Assert
        assertThat(entreAvantLaLiberation).isFalse();
        assertThat(premier.get(DELAI_SECONDES, TimeUnit.SECONDS)).isTrue();
        assertThat(second.get(DELAI_SECONDES, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    default void doitLaisserPasserUnAutreFournisseurSansAttendre() throws Exception {
        // Arrange
        SerialisationChargements verrou = serialisation(COURTE);
        CountDownLatch premierEntre = new CountDownLatch(1);
        CountDownLatch premierLibere = new CountDownLatch(1);
        CompletableFuture<Boolean> premier = CompletableFuture.supplyAsync(() -> verrou.sousVerrou(locataire(), fournisseur(), () -> {
            premierEntre.countDown();
            return attendre(premierLibere);
        }));
        premierEntre.await(DELAI_SECONDES, TimeUnit.SECONDS);

        // Act
        String autre = verrou.sousVerrou(locataire(), fournisseur(), () -> "autre fournisseur");

        // Assert
        premierLibere.countDown();
        assertThat(autre).isEqualTo("autre fournisseur");
        assertThat(premier.get(DELAI_SECONDES, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    default void doitRefuserAuDelaDuDelaiDAttente() throws Exception {
        // Arrange
        SerialisationChargements verrou = serialisation(COURTE);
        LocataireId locataire = locataire();
        FournisseurId fournisseur = fournisseur();
        CountDownLatch premierEntre = new CountDownLatch(1);
        CountDownLatch premierLibere = new CountDownLatch(1);
        CompletableFuture<Boolean> premier = CompletableFuture.supplyAsync(() -> verrou.sousVerrou(locataire, fournisseur, () -> {
            premierEntre.countDown();
            return attendre(premierLibere);
        }));
        premierEntre.await(DELAI_SECONDES, TimeUnit.SECONDS);

        // Act
        Throwable leve = catchThrowable(() -> verrou.sousVerrou(locataire, fournisseur, () -> true));

        // Assert
        premierLibere.countDown();
        assertThat(leve).isInstanceOf(ChargementEnCours.class);
        assertThat(premier.get(DELAI_SECONDES, TimeUnit.SECONDS)).isTrue();
    }

    private static FournisseurId fournisseur() {
        return new FournisseurId(UUID.randomUUID());
    }

    private static boolean attendre(CountDownLatch liberation) {
        try {
            return liberation.await(DELAI_SECONDES, TimeUnit.SECONDS);
        } catch (InterruptedException interruption) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
