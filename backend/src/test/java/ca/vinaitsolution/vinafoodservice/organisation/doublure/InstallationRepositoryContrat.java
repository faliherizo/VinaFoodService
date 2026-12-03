package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.UniteRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UniteId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des ports d'écriture du module organisation, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface InstallationRepositoryContrat {

    InstallationRepository installations();

    UniteRepository unites();

    @Test
    default void doitRelireUneInstallationFermeeDansSonTenant() {
        // Arrange
        Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()), "HGAT");
        installations().ajouter(installation);
        installation.fermer(LocalDate.parse("2027-03-31"));
        installations().mettreAJour(installation);

        // Act
        Optional<Installation> relue = installations().charger(installation.locataire(), installation.id());

        // Assert
        assertThat(relue).get().usingRecursiveComparison().isEqualTo(installation);
    }

    @Test
    default void doitRelireLeTypeDUneInstallation() {
        // Arrange
        Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()), "HGAT");
        installation.classer(new TypeInstallationId(UUID.randomUUID()));
        installations().ajouter(installation);

        // Act
        Optional<Installation> relue = installations().charger(installation.locataire(), installation.id());

        // Assert
        assertThat(relue).get().extracting(Installation::type).isEqualTo(installation.type());
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()), "HGAT");
        installations().ajouter(installation);

        // Act
        Optional<Installation> relue = installations().charger(new LocataireId(UUID.randomUUID()), installation.id());

        // Assert
        assertThat(relue).isEmpty();
    }

    @Test
    default void doitRefuserUnCodeDInstallationDejaUtiliseDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        installations().ajouter(OrganisationFabrique.installation(locataire, "HGAT"));
        Installation doublon = OrganisationFabrique.installation(locataire, "HGAT");

        // Act & Assert
        assertThatExceptionOfType(CodeDejaUtilise.class).isThrownBy(() -> installations().ajouter(doublon));
    }

    @Test
    default void doitRefuserUnCodeDUniteDejaUtiliseDansLInstallation() {
        // Arrange
        Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()), "HGAT");
        installations().ajouter(installation);
        unites().ajouter(installation.ouvrirUnite(new UniteId(UUID.randomUUID()), OrganisationFabrique.description("4E")));
        var doublon = installation.ouvrirUnite(new UniteId(UUID.randomUUID()), OrganisationFabrique.description("4E"));

        // Act & Assert
        assertThatExceptionOfType(CodeDejaUtilise.class).isThrownBy(() -> unites().ajouter(doublon));
    }
}
