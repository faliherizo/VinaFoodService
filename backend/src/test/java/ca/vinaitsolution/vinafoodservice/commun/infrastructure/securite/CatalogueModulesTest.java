package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.securite.ReglesAccesOrganisation;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.securite.ReglesAccesReferentiel;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Catalogue des modules déduit des règles d'accès (ADR 0019) : module = paquet ; une permission n'appartient qu'à un module. */
class CatalogueModulesTest {

    /** Règles d'accès du module « commun » (paquet de ce test) déclarant une permission donnée. */
    private record ReglesCommunes(String permission) implements ReglesAcces {

        @Override
        public void appliquer(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
            autorisations.requestMatchers(HttpMethod.GET, "/essai").hasAuthority(permission);
        }

        @Override
        public Set<String> permissions() {
            return Set.of(permission);
        }
    }

    @Test
    void doitRattacherChaquePermissionAuModuleDeSonPaquet() {
        // Act
        CatalogueModules catalogue = new CatalogueModules(List.of(new ReglesAccesReferentiel(), new ReglesAccesOrganisation(),
                new ReglesCommunes("commun.essai"), new ReglesCommunes("commun.essai")));

        // Assert
        assertThat(catalogue.moduleDe("referentiel.lire")).contains("referentiel");
        assertThat(catalogue.moduleDe("organisation.lire")).contains("organisation");
        assertThat(catalogue.moduleDe("plateforme.locataires.lire")).isEmpty();
        assertThat(catalogue.modules()).containsExactly("commun", "organisation", "referentiel");
    }

    @Test
    void doitRefuserUnePermissionDeclareeParDeuxModules() {
        // Arrange
        List<ReglesAcces> regles = List.of(new ReglesAccesReferentiel(), new ReglesCommunes("referentiel.lire"));

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new CatalogueModules(regles)).withMessageContaining("referentiel.lire");
    }
}
