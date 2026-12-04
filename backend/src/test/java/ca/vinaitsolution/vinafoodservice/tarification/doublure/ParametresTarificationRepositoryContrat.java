package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ParametresTarificationRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat du port des paramètres de tarification, exécuté contre la doublure et contre PostgreSQL (LSP) : absents avant le premier
 * enregistrement, relus ensuite dans leur tenant seulement, écrits sur la version lue.
 */
public interface ParametresTarificationRepositoryContrat {

    ParametresTarificationRepository parametres();

    @Test
    default void doitNeRienRelireAvantLePremierEnregistrement() {
        // Arrange
        LocataireId locataire = TarificationFabrique.locataire();

        // Act
        Optional<ParametresTarification> relus = parametres().charger(locataire);

        // Assert
        assertThat(relus).isEmpty();
    }

    @Test
    default void doitRelireLesParametresDuPremierEnregistrement() {
        // Arrange
        ParametresTarification premiers = TarificationFabrique.parametres(TarificationFabrique.locataire(), 40);

        // Act
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);

        // Assert
        assertThat(parametres().charger(premiers.locataire())).get().usingRecursiveComparison().isEqualTo(premiers);
    }

    @Test
    default void doitRelireLesParametresRemplacesSurLaVersionLue() {
        // Arrange
        ParametresTarification premiers = TarificationFabrique.parametres(TarificationFabrique.locataire(), 40);
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresTarification seconds = premiers.remplacer(new SeuilVariation(15), TarificationFabrique.surVersion(premiers));

        // Act
        parametres().enregistrer(seconds, new VersionAgregat(1));

        // Assert
        assertThat(parametres().charger(premiers.locataire())).get().usingRecursiveComparison().isEqualTo(seconds);
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        parametres().enregistrer(TarificationFabrique.parametres(TarificationFabrique.locataire(), 40), VersionAgregat.INITIALE);

        // Act
        Optional<ParametresTarification> relus = parametres().charger(TarificationFabrique.locataire());

        // Assert
        assertThat(relus).isEmpty();
    }

    @Test
    default void doitRefuserUnSecondPremierEnregistrement() {
        // Arrange
        LocataireId locataire = TarificationFabrique.locataire();
        parametres().enregistrer(TarificationFabrique.parametres(locataire, 40), VersionAgregat.INITIALE);
        ParametresTarification concurrents = TarificationFabrique.parametres(locataire, 60);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres().enregistrer(concurrents, VersionAgregat.INITIALE))
                .extracting(ModificationConcurrente::sujetAuteur, ModificationConcurrente::modifieLe)
                .containsExactly(Optional.of(TarificationFabrique.AUTEUR.sujet()), TarificationFabrique.INSTANT.plusSeconds(60));
    }

    @Test
    default void doitRefuserUneVersionLueDepassee() {
        // Arrange
        ParametresTarification premiers = TarificationFabrique.parametres(TarificationFabrique.locataire(), 40);
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresTarification seconds = premiers.remplacer(new SeuilVariation(15), TarificationFabrique.surVersion(premiers));
        parametres().enregistrer(seconds, new VersionAgregat(1));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> parametres().enregistrer(seconds, new VersionAgregat(1)));
    }

    @Test
    default void doitRefuserUneVersionLueSansParametresEnregistres() {
        // Arrange
        ParametresTarification premiers = TarificationFabrique.parametres(TarificationFabrique.locataire(), 40);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres().enregistrer(premiers, new VersionAgregat(3)))
                .extracting(ModificationConcurrente::sujetAuteur, ModificationConcurrente::modifieLe)
                .containsExactly(Optional.empty(), Instant.EPOCH);
    }
}
