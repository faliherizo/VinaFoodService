package ca.vinaitsolution.vinafoodservice.referentiel.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.TypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CodeTypeIdentifiantDejaUtilise;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.TypeIdentifiantRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Justification;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat observable du port (LSP, normes §2) : exécuté contre chaque implémentation, erreurs comprises. */
public interface TypeIdentifiantRepositoryContrat {

    TypeIdentifiantRepository repository();

    @Test
    default void doitRelireUnTypeAjouteDansSonTenant() {
        // Arrange
        TypeIdentifiant type = TypesIdentifiantFabrique.type(TypesIdentifiantFabrique.nouveauLocataire(),
                TypesIdentifiantFabrique.matricule());
        repository().ajouter(type);

        // Act
        Optional<TypeIdentifiant> relu = repository().charger(type.locataire(), type.id());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().isEqualTo(type);
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        TypeIdentifiant type = TypesIdentifiantFabrique.type(TypesIdentifiantFabrique.nouveauLocataire(),
                TypesIdentifiantFabrique.matricule());
        repository().ajouter(type);

        // Act
        Optional<TypeIdentifiant> relu = repository().charger(TypesIdentifiantFabrique.nouveauLocataire(), type.id());

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitRefuserUnCodeDejaUtiliseDansLeTenant() {
        // Arrange
        LocataireId locataire = TypesIdentifiantFabrique.nouveauLocataire();
        repository().ajouter(TypesIdentifiantFabrique.type(locataire, TypesIdentifiantFabrique.matricule()));
        TypeIdentifiant doublon = TypesIdentifiantFabrique.type(locataire, TypesIdentifiantFabrique.matricule());

        // Act & Assert
        assertThatExceptionOfType(CodeTypeIdentifiantDejaUtilise.class).isThrownBy(() -> repository().ajouter(doublon));
    }

    @Test
    default void doitAccepterLeMemeCodeDansUnAutreTenant() {
        // Arrange
        repository().ajouter(TypesIdentifiantFabrique.type(TypesIdentifiantFabrique.nouveauLocataire(),
                TypesIdentifiantFabrique.matricule()));
        TypeIdentifiant ailleurs = TypesIdentifiantFabrique.type(TypesIdentifiantFabrique.nouveauLocataire(),
                TypesIdentifiantFabrique.matricule());

        // Act
        repository().ajouter(ailleurs);

        // Assert
        assertThat(repository().charger(ailleurs.locataire(), ailleurs.id())).isPresent();
    }

    @Test
    default void doitConserverLActivationEtSaJustification() {
        // Arrange
        TypeIdentifiant type = TypesIdentifiantFabrique.type(TypesIdentifiantFabrique.nouveauLocataire(),
                TypesIdentifiantFabrique.nas());
        repository().ajouter(type);
        type.activer(Optional.of(new Justification("Programme provincial de salubrité X")));

        // Act
        repository().mettreAJour(type);

        // Assert
        assertThat(repository().charger(type.locataire(), type.id())).get()
                .extracting(TypeIdentifiant::activation).usingRecursiveComparison().isEqualTo(type.activation());
    }
}
