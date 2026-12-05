package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.ParametresNutrition;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.ParametresNutritionRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat du port des paramètres de nutrition (VF-05b), exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface ParametresNutritionRepositoryContrat {

    UniteId GRAMME = new UniteId(UUID.fromString("00000000-0000-4000-8000-00000000a009"));

    ParametresNutritionRepository parametres();

    private static ParametresNutrition designes(LocataireId locataire) {
        return ParametresNutrition.parDefaut(locataire).designer(GRAMME, RecetteFabrique.modification(0));
    }

    private static LocataireId nouveau() {
        return new LocataireId(UUID.randomUUID());
    }

    @Test
    default void doitNeRienRelireAvantLaPremiereDesignation() {
        // Arrange
        LocataireId locataire = nouveau();

        // Act
        Optional<ParametresNutrition> relus = parametres().charger(locataire);

        // Assert
        assertThat(relus).isEmpty();
    }

    @Test
    default void doitRelireLaPremiereDesignation() {
        // Arrange
        ParametresNutrition premiers = designes(nouveau());

        // Act
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);

        // Assert
        assertThat(parametres().charger(premiers.locataire())).get().usingRecursiveComparison().isEqualTo(premiers);
    }

    @Test
    default void doitRelireUneNouvelleDesignationSurLaVersionLue() {
        // Arrange
        ParametresNutrition premiers = designes(nouveau());
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresNutrition seconds = premiers.designer(RecetteFabrique.KG, RecetteFabrique.modification(1));

        // Act
        parametres().enregistrer(seconds, new VersionAgregat(1));

        // Assert
        assertThat(parametres().charger(premiers.locataire())).get().usingRecursiveComparison().isEqualTo(seconds);
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        parametres().enregistrer(designes(nouveau()), VersionAgregat.INITIALE);

        // Act
        Optional<ParametresNutrition> relus = parametres().charger(nouveau());

        // Assert
        assertThat(relus).isEmpty();
    }

    @Test
    default void doitRefuserUneSecondePremiereDesignationEnNommantLAuteur() {
        // Arrange
        LocataireId locataire = nouveau();
        parametres().enregistrer(designes(locataire), VersionAgregat.INITIALE);
        ParametresNutrition concurrents = designes(locataire);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres().enregistrer(concurrents, VersionAgregat.INITIALE))
                .extracting(ModificationConcurrente::sujetAuteur, ModificationConcurrente::modifieLe)
                .containsExactly(Optional.of(RecetteFabrique.AUTEUR.sujet()), RecetteFabrique.INSTANT.plusSeconds(60));
    }

    @Test
    default void doitRefuserUneVersionLueDepassee() {
        // Arrange
        ParametresNutrition premiers = designes(nouveau());
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresNutrition seconds = premiers.designer(RecetteFabrique.KG, RecetteFabrique.modification(1));
        parametres().enregistrer(seconds, new VersionAgregat(1));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> parametres().enregistrer(seconds, new VersionAgregat(1)));
    }

    @Test
    default void doitRefuserUneVersionLueSansParametresEnregistres() {
        // Arrange
        ParametresNutrition premiers = designes(nouveau());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres().enregistrer(premiers, new VersionAgregat(3)))
                .extracting(ModificationConcurrente::sujetAuteur, ModificationConcurrente::modifieLe)
                .containsExactly(Optional.empty(), Instant.EPOCH);
    }
}
