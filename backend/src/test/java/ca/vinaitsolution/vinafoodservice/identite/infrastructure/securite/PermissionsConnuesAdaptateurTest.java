package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite.adaptateur.PermissionsConnuesAdaptateur;
import org.junit.jupiter.api.Test;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Catalogue des permissions et marquage des fonctions administratives (ADR 0007, ADR 0111). */
class PermissionsConnuesAdaptateurTest {

    private record Regles(Set<String> permissions, Set<String> permissionsAdministratives) implements ReglesAcces {

        @Override
        public void appliquer(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
            // Aucune route : seul le catalogue est éprouvé ici.
        }
    }

    @Test
    void doitReunirLesPermissionsEtLesFonctionsAdministrativesDesModules() {
        // Arrange
        List<ReglesAcces> regles = List.of(new Regles(Set.of("menu.lire", "menu.ecrire"), Set.of()),
                new Regles(Set.of("audit.preuves.exporter"), Set.of("audit.preuves.exporter")));

        // Act
        PermissionsConnuesAdaptateur catalogue = new PermissionsConnuesAdaptateur(regles);

        // Assert
        assertThat(catalogue.connues()).containsExactlyInAnyOrder("menu.lire", "menu.ecrire", "audit.preuves.exporter");
        assertThat(catalogue.administratives()).containsExactly("audit.preuves.exporter");
    }

    @Test
    void doitRefuserDeDemarrerSurUneFonctionAdministrativeHorsCatalogue() {
        // Arrange
        List<ReglesAcces> regles = List.of(new Regles(Set.of("menu.lire"), Set.of("menu.administrer")));

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new PermissionsConnuesAdaptateur(regles));
    }
}
