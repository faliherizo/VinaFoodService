package ca.vinaitsolution.vinafoodservice.organisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.UniteRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Port publié aux autres modules sur PostgreSQL réel (RLS forcée) : installations et unités du seul tenant ; un identifiant mal
 * formé ou étranger ne désigne rien.
 */
class RepertoireInstallationsAdaptateurTest extends IntegrationPostgres {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private RepertoireInstallations repertoire;

    @Autowired
    private InstallationRepository installations;

    @Autowired
    private UniteRepository unites;

    private Installation camp;

    @BeforeEach
    void ouvrirUnCampEtSaCuisine() {
        camp = OrganisationFabrique.installation(locataire, "CAMP");
        installations.ajouter(camp);
        unites.ajouter(camp.ouvrirUnite(new UniteId(UUID.randomUUID()), OrganisationFabrique.description("CUISINE")));
    }

    @Test
    void doitRendreLInstallationDuTenantParSonIdentifiant() {
        // Act
        Optional<InstallationVue> vue = repertoire.installation(locataire, camp.id().valeur().toString());

        // Assert
        assertThat(vue).get().satisfies(installation -> {
            assertThat(installation.code()).isEqualTo("CAMP");
            assertThat(installation.estActive()).isTrue();
        });
    }

    @Test
    void doitIgnorerUnIdentifiantMalForme() {
        // Act
        Optional<InstallationVue> vue = repertoire.installation(locataire, "pas-un-uuid");

        // Assert
        assertThat(vue).isEmpty();
    }

    @Test
    void doitTaireLInstallationAUnAutreTenant() {
        // Act
        Optional<InstallationVue> vue = repertoire.installation(new LocataireId(UUID.randomUUID()), camp.id().valeur().toString());

        // Assert
        assertThat(vue).isEmpty();
    }

    @Test
    void doitRendreLUniteParSonCode() {
        // Act
        Optional<UniteVue> cuisine = repertoire.unite(locataire, camp.id().valeur().toString(), "CUISINE");

        // Assert
        assertThat(cuisine).get().extracting(UniteVue::installationId).isEqualTo(camp.id().valeur());
    }

    @Test
    void doitNeRienRendrePourUnCodeDUniteInconnu() {
        // Act
        Optional<UniteVue> inconnue = repertoire.unite(locataire, camp.id().valeur().toString(), "SALLE");

        // Assert
        assertThat(inconnue).isEmpty();
    }

    @Test
    void doitListerLesInstallationsActives() {
        // Act
        List<InstallationVue> liste = repertoire.installations(locataire);

        // Assert
        assertThat(liste).extracting(InstallationVue::code).containsExactly("CAMP");
    }

    @Test
    void doitListerLesUnitesDesInstallations() {
        // Act
        List<UniteVue> toutes = repertoire.unites(locataire);

        // Assert
        assertThat(toutes).extracting(UniteVue::code).containsExactly("CUISINE");
    }
}
