package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ClassementsLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ClassementVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ClassementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ClassementMetsRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamillesDuMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des classements des mets par familles (écriture et lecture), exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface ClassementMetsRepositoryContrat {

    ClassementMetsRepository classements();

    ClassementsLecture lecture();

    @Test
    default void doitRelireUnPremierClassementDansSonTenant() {
        // Arrange
        ClassementMets classe = classe(new LocataireId(UUID.randomUUID()), CompositionFabrique.recette(), 0);
        classements().enregistrer(classe, VersionAgregat.INITIALE);

        // Act
        Optional<ClassementMets> relu = classements().charger(classe.locataire(), classe.recette());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().isEqualTo(classe);
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        ClassementMets classe = classe(new LocataireId(UUID.randomUUID()), CompositionFabrique.recette(), 0);
        classements().enregistrer(classe, VersionAgregat.INITIALE);

        // Act
        Optional<ClassementMets> relu = classements().charger(new LocataireId(UUID.randomUUID()), classe.recette());

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitReclasserSurLaVersionLue() {
        // Arrange
        ClassementMets classe = classe(new LocataireId(UUID.randomUUID()), CompositionFabrique.recette(), 0);
        classements().enregistrer(classe, VersionAgregat.INITIALE);
        ClassementMets reclasse = classe.remplacer(FamillesDuMets.AUCUNE, CompositionFabrique.modification(1, CompositionFabrique.CONTRATS));
        classements().enregistrer(reclasse, new VersionAgregat(1));

        // Act
        Optional<ClassementMets> relu = classements().charger(classe.locataire(), classe.recette());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().isEqualTo(reclasse);
    }

    @Test
    default void doitRefuserUnPremierClassementConcurrent() {
        // Arrange
        ClassementMets classe = classe(new LocataireId(UUID.randomUUID()), CompositionFabrique.recette(), 0);
        classements().enregistrer(classe, VersionAgregat.INITIALE);
        ClassementMets concurrent = classe(classe.locataire(), classe.recette(), 0);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> classements().enregistrer(concurrent, VersionAgregat.INITIALE));
    }

    @Test
    default void doitRefuserUnReclassementSurUneVersionDepassee() {
        // Arrange
        ClassementMets classe = classe(new LocataireId(UUID.randomUUID()), CompositionFabrique.recette(), 0);
        classements().enregistrer(classe, VersionAgregat.INITIALE);
        ClassementMets perime = classe.remplacer(FamillesDuMets.AUCUNE, CompositionFabrique.modification(1, CompositionFabrique.CONTRATS))
                .remplacer(FamillesDuMets.AUCUNE, CompositionFabrique.modification(2, CompositionFabrique.CONTRATS));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> classements().enregistrer(perime, new VersionAgregat(2)));
    }

    @Test
    default void doitRendreLesClassementsDesSeulsMetsDemandes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ClassementMets premier = classe(locataire, CompositionFabrique.recette(), 0);
        ClassementMets autre = classe(locataire, CompositionFabrique.recette(), 0);
        classements().enregistrer(premier, VersionAgregat.INITIALE);
        classements().enregistrer(autre, VersionAgregat.INITIALE);
        RecetteId jamaisClasse = CompositionFabrique.recette();
        classements().enregistrer(classe(new LocataireId(UUID.randomUUID()), jamaisClasse, 0), VersionAgregat.INITIALE);

        // Act
        List<ClassementVue> lus = lecture().familles(locataire, Set.of(premier.recette(), jamaisClasse));

        // Assert
        assertThat(lus).extracting(ClassementVue::recetteId).containsExactly(premier.recette().valeur());
    }

    @Test
    default void doitLireLesFamillesEtLaVersionDesMetsDemandes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ClassementMets classe = classe(locataire, CompositionFabrique.recette(), 0);
        classements().enregistrer(classe, VersionAgregat.INITIALE);

        // Act
        List<ClassementVue> lus = lecture().familles(locataire, Set.of(classe.recette(), CompositionFabrique.recette()));

        // Assert
        assertThat(lus).containsExactly(new ClassementVue(classe.recette().valeur(),
                classe.familles().familles().stream().map(FamilleId::valeur).collect(java.util.stream.Collectors.toSet()), 1));
    }

    @Test
    default void doitNeRienLireSansMetsDemande() {
        // Act
        List<ClassementVue> lus = lecture().familles(new LocataireId(UUID.randomUUID()), Set.of());

        // Assert
        assertThat(lus).isEmpty();
    }

    /** Mets classé dans deux familles, sur la version lue. */
    private static ClassementMets classe(LocataireId locataire, RecetteId recette, long versionLue) {
        return ClassementMets.jamaisClasse(locataire, recette).remplacer(
                new FamillesDuMets(Set.of(CompositionFabrique.famille(), CompositionFabrique.famille())),
                CompositionFabrique.modification(versionLue, CompositionFabrique.CHEF));
    }
}
