package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Region;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.LieuStockageRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.RegionRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Implantation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeActivite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeLieuId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des ports d'écriture du module organisation, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface InstallationRepositoryContrat {

    InstallationRepository installations();

    LieuStockageRepository lieux();

    RegionRepository regions();

    @Test
    default void doitRelireUneInstallationFermeeDansSonTenant() {
        // Arrange
        Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()), "CAMP");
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
        Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()), "CAMP");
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
        Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()), "CAMP");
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
        installations().ajouter(OrganisationFabrique.installation(locataire, "CAMP"));
        Installation doublon = OrganisationFabrique.installation(locataire, "CAMP");

        // Act & Assert
        assertThatExceptionOfType(CodeDejaUtilise.class).isThrownBy(() -> installations().ajouter(doublon));
    }

    @Test
    default void doitRefuserUnCodeDeLieuDeStockageDejaUtiliseDansLeSite() {
        // Arrange
        Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()), "CAMP");
        installations().ajouter(installation);
        lieux().ajouter(installation.ouvrirLieuStockage(new LieuStockageId(UUID.randomUUID()), OrganisationFabrique.description("FROID"),
                Optional.of(new TypeLieuId(UUID.randomUUID()))));
        var doublon = installation.ouvrirLieuStockage(new LieuStockageId(UUID.randomUUID()), OrganisationFabrique.description("FROID"),
                Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(CodeDejaUtilise.class).isThrownBy(() -> lieux().ajouter(doublon))
                .extracting(CodeDejaUtilise::code).isEqualTo(CodeDejaUtilise.LIEU_STOCKAGE);
    }

    @Test
    default void doitRelireLImplantationDUnSite() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Region nord = OrganisationFabrique.region(locataire, "NORD");
        regions().ajouter(nord);
        Installation installation = new Installation(new InstallationId(UUID.randomUUID()), locataire,
                OrganisationFabrique.description("CAMP"), new Implantation(PeriodeActivite.ouverteLe(OrganisationFabrique.OUVERTURE),
                new FuseauHoraire("America/Edmonton"), Optional.of(nord.id()), Optional.of(new Capacite(240))));
        installations().ajouter(installation);

        // Act
        Optional<Installation> relue = installations().charger(locataire, installation.id());

        // Assert
        assertThat(relue).get().extracting(Installation::implantation).isEqualTo(installation.implantation());
    }

    @Test
    default void doitSavoirQuUneRegionExisteDansSonTenant() {
        // Arrange
        Region nord = OrganisationFabrique.region(new LocataireId(UUID.randomUUID()), "NORD");
        regions().ajouter(nord);

        // Act
        boolean existe = regions().existe(nord.locataire(), nord.id());

        // Assert
        assertThat(existe).isTrue();
    }

    @Test
    default void doitIgnorerUneRegionDUnAutreTenant() {
        // Arrange
        Region nord = OrganisationFabrique.region(new LocataireId(UUID.randomUUID()), "NORD");
        regions().ajouter(nord);

        // Act
        boolean ailleurs = regions().existe(new LocataireId(UUID.randomUUID()), nord.id());

        // Assert
        assertThat(ailleurs).isFalse();
    }

    @Test
    default void doitRefuserUnCodeDeRegionDejaUtiliseDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        regions().ajouter(OrganisationFabrique.region(locataire, "NORD"));
        Region doublon = OrganisationFabrique.region(locataire, "NORD");

        // Act & Assert
        assertThatExceptionOfType(CodeDejaUtilise.class).isThrownBy(() -> regions().ajouter(doublon))
                .extracting(CodeDejaUtilise::code).isEqualTo(CodeDejaUtilise.REGION);
    }
}
