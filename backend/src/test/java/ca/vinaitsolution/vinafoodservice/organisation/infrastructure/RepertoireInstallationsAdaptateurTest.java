package ca.vinaitsolution.vinafoodservice.organisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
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
 * Port publié aux autres modules sur PostgreSQL réel (RLS forcée) : les sites du seul tenant ; un identifiant mal
 * formé ou étranger ne désigne rien.
 */
class RepertoireInstallationsAdaptateurTest extends IntegrationPostgres {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private RepertoireInstallations repertoire;

    @Autowired
    private InstallationRepository installations;

    private Installation camp;

    @BeforeEach
    void ouvrirUnCamp() {
        camp = OrganisationFabrique.installation(locataire, "CAMP");
        installations.ajouter(camp);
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
    void doitListerLesSitesDuTenant() {
        // Act
        List<InstallationVue> liste = repertoire.installations(locataire);

        // Assert
        assertThat(liste).extracting(InstallationVue::code).containsExactly("CAMP");
    }
}
