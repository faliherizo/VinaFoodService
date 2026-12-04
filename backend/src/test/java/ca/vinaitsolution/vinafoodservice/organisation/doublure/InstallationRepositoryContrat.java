package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Region;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.LieuStockageRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.RegionRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CleInstallation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Implantation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeActivite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.ReglageSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeLieuId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Contrat des ports d'écriture du module organisation, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface InstallationRepositoryContrat {

    InstallationRepository installations();

    LieuStockageRepository lieux();

    RegionRepository regions();

    /** Instant d'une modification, postérieur à la création ; à la seconde, comme en base. */
    Instant APRES = OrganisationFabrique.CREATION.plusSeconds(3_600);

    @Test
    default void doitEnregistrerLeReglageEtLaRevisionSurLaVersionLue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Region sud = OrganisationFabrique.region(locataire, "SUD");
        regions().ajouter(sud);
        Installation installation = OrganisationFabrique.installation(locataire, "CAMP");
        installations().ajouter(installation);
        VersionAgregat lue = installation.revision().version();
        installation.modifier(new ReglageSite(new NomStructure("Camp du lac"), new FuseauHoraire("America/Vancouver"),
                Optional.of(sud.id()), Optional.of(new Capacite(80))), OrganisationFabrique.surLaVersionCourante(installation, APRES));

        // Act
        installations().mettreAJour(installation, lue);

        // Assert
        assertThat(installations().charger(locataire, installation.id())).get().usingRecursiveComparison().isEqualTo(installation);
    }

    @Test
    default void doitRefuserUneEcriturePrepareeSurUneVersionDepassee() {
        // Arrange
        Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()), "CAMP");
        installations().ajouter(installation);
        Installation premiere = installations().charger(installation.locataire(), installation.id()).orElseThrow();
        Installation seconde = installations().charger(installation.locataire(), installation.id()).orElseThrow();
        VersionAgregat lue = premiere.revision().version();
        premiere.fermer(LocalDate.parse("2027-03-31"), OrganisationFabrique.surLaVersionCourante(premiere, APRES));
        installations().mettreAJour(premiere, lue);
        seconde.fermer(LocalDate.parse("2027-06-30"), OrganisationFabrique.surLaVersionCourante(seconde, APRES.plusSeconds(60)));

        // Act
        Throwable refus = catchThrowable(() -> installations().mettreAJour(seconde, lue));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ModificationConcurrente.class, conflit -> {
            assertThat(conflit.sujetAuteur()).contains(OrganisationFabrique.AUTEUR.sujet());
            assertThat(conflit.modifieLe()).isEqualTo(APRES);
        });
        assertThat(installations().charger(installation.locataire(), installation.id())).get()
                .extracting(relue -> relue.periode().activeAu()).isEqualTo(Optional.of(LocalDate.parse("2027-03-31")));
    }

    @Test
    default void doitRefuserLaMiseAJourDUnSiteAbsentDuTenant() {
        // Arrange
        Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()), "CAMP");
        VersionAgregat lue = installation.revision().version();
        installation.fermer(LocalDate.parse("2027-03-31"), OrganisationFabrique.surLaVersionCourante(installation, APRES));

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> installations().mettreAJour(installation, lue));
    }

    @Test
    default void doitRelireUneInstallationFermeeDansSonTenant() {
        // Arrange
        Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()), "CAMP");
        installations().ajouter(installation);
        VersionAgregat lue = installation.revision().version();
        installation.fermer(LocalDate.parse("2027-03-31"), OrganisationFabrique.surLaVersionCourante(installation, APRES));
        installations().mettreAJour(installation, lue);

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
        Installation installation = new Installation(new CleInstallation(locataire, new InstallationId(UUID.randomUUID())),
                OrganisationFabrique.description("CAMP"), new Implantation(PeriodeActivite.ouverteLe(OrganisationFabrique.OUVERTURE),
                new FuseauHoraire("America/Edmonton"), Optional.of(nord.id()), Optional.of(new Capacite(240))),
                Revision.initiale(OrganisationFabrique.AUTEUR, OrganisationFabrique.CREATION));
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
