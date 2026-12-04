package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.SerialisationChargements;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ChargementEnCours;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Contrat du verrou des chargements (VF-03c), exécuté contre la doublure et contre PostgreSQL (LSP) : résultat rendu, exception
 * propagée et verrou libéré, même couple sérialisé, autre fournisseur ou autre tenant sans attente, attente bornée, et attente
 * inférieure à 1 ms refusée à la construction.
 */
public interface SerialisationChargementsContrat {

    Duration COURTE = Duration.ofMillis(300);
    long DELAI_SECONDES = Occupation.DELAI_SECONDES;

    /** Verrou dont l'attente est bornée au délai donné. */
    SerialisationChargements serialisation(Duration attente);

    /** Un tenant nouveau à chaque appel (identifiant aléatoire : le verrou ne lit aucune table du tenant). */
    LocataireId locataire();

    @Test
    default void doitRefuserUneAttenteDeMoinsDUneMilliseconde() {
        // Act & Assert
        assertThatThrownBy(() -> serialisation(Duration.ofNanos(999_999))).isInstanceOf(IllegalArgumentException.class);
    }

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
        Occupation premier = Occupation.prendre(verrou, locataire, fournisseur);

        // Act
        CompletableFuture<String> second = premier.lancer(() -> verrou.sousVerrou(locataire, fournisseur, () -> "second"));

        // Assert
        assertThat(catchThrowable(() -> second.get(COURTE.toMillis(), TimeUnit.MILLISECONDS))).isNotNull();
        assertThat(premier.terminer()).isTrue();
        assertThat(second.get(DELAI_SECONDES, TimeUnit.SECONDS)).isEqualTo("second");
    }

    @Test
    default void doitLaisserPasserUnAutreFournisseurDuMemeTenant() {
        // Arrange
        SerialisationChargements verrou = serialisation(COURTE);
        LocataireId locataire = locataire();
        Occupation premier = Occupation.prendre(verrou, locataire, fournisseur());

        // Act
        String autre = verrou.sousVerrou(locataire, fournisseur(), () -> "autre fournisseur");

        // Assert
        assertThat(autre).isEqualTo("autre fournisseur");
        assertThat(premier.terminer()).isTrue();
    }

    @Test
    default void doitLaisserPasserLeMemeFournisseurDUnAutreTenant() {
        // Arrange
        SerialisationChargements verrou = serialisation(COURTE);
        FournisseurId fournisseur = fournisseur();
        Occupation premier = Occupation.prendre(verrou, locataire(), fournisseur);

        // Act
        String autre = verrou.sousVerrou(locataire(), fournisseur, () -> "autre tenant");

        // Assert
        assertThat(autre).isEqualTo("autre tenant");
        assertThat(premier.terminer()).isTrue();
    }

    @Test
    default void doitRefuserAuDelaDuDelaiDAttente() {
        // Arrange
        SerialisationChargements verrou = serialisation(COURTE);
        LocataireId locataire = locataire();
        FournisseurId fournisseur = fournisseur();
        Occupation premier = Occupation.prendre(verrou, locataire, fournisseur);

        // Act
        Throwable leve = catchThrowable(() -> verrou.sousVerrou(locataire, fournisseur, () -> true));

        // Assert
        assertThat(leve).isInstanceOf(ChargementEnCours.class);
        assertThat(premier.terminer()).isTrue();
    }

    private static FournisseurId fournisseur() {
        return new FournisseurId(UUID.randomUUID());
    }
}
