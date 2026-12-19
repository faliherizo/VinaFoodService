package ca.vinaitsolution.vinafoodservice.securite;

import ca.vinaitsolution.vinafoodservice.identite.application.port.PermissionsAdministratives;
import ca.vinaitsolution.vinafoodservice.identite.application.port.PermissionsConnues;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Test d'architecture du second facteur (ENF-10, ADR 0111 §4) : chaque route d'administration exige une permission que le catalogue
 * marque comme fonction administrative. Une session dotée de toutes les autres permissions y est refusée (403) ; sinon, la route
 * échapperait au second facteur exigé par le tenant.
 */
class RoutesAdministrationProtegeesTest extends IntegrationPostgres {

    private static final List<String> PREFIXES = List.of("/api/v1/acces/", "/api/v1/configuration/", "/api/v1/audit/",
            "/api/v1/retention/", "/api/v1/portabilite/", "/api/v1/securite/", "/api/v1/licences/");
    /**
     * Routes ouvertes à toute session du tenant, par conception : la configuration de la session (langue, modules actifs) et l'aide
     * contextuelle d'un écran ne sont pas des fonctions d'administration.
     */
    private static final Set<String> OUVERTES_A_TOUTE_SESSION = Set.of("GET /api/v1/configuration/session",
            "GET /api/v1/configuration/aides/{cle}");
    /**
     * Routes de ces préfixes servies à des rôles d'exploitation, par conception : le journal des saisies se lit dans la portée des
     * sites (chef cuisinier, gérant du prestataire) ; seule l'identification des auteurs est une fonction administrative
     * ({@code audit.saisies.identifier} ; EF-62, ADR 0156, matrice des opérations de VF-31).
     */
    private static final Set<String> EXPLOITATION = Set.of("GET /api/v1/audit/saisies");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping correspondances;
    @Autowired
    private PermissionsConnues catalogue;
    @Autowired
    private PermissionsAdministratives administratives;

    @Test
    void doitExigerUneFonctionAdministrativeSurChaqueRouteDAdministration() throws Exception {
        // Arrange
        String jeton = Jetons.porteur(UUID.randomUUID(), catalogue.connues().stream()
                .filter(permission -> !administratives.administratives().contains(permission)).sorted().toArray(String[]::new));
        List<String> routes = routesAdministration();

        // Act
        List<String> nonProtegees = nonRefusees(jeton, routes);

        // Assert
        assertThat(routes).hasSizeGreaterThan(40).containsAll(OUVERTES_A_TOUTE_SESSION);
        assertThat(routes).containsAll(EXPLOITATION);
        assertThat(nonProtegees).isEqualTo(List.copyOf(EXPLOITATION));
    }

    private List<String> routesAdministration() {
        return correspondances.getHandlerMethods().keySet().stream().flatMap(RoutesAdministrationProtegeesTest::routes)
                .filter(route -> PREFIXES.stream().anyMatch(prefixe -> route.substring(route.indexOf(' ') + 1).startsWith(prefixe)))
                .sorted().toList();
    }

    private static Stream<String> routes(RequestMappingInfo info) {
        Set<RequestMethod> methodes = info.getMethodsCondition().getMethods();
        Stream<RequestMethod> servies = methodes.isEmpty() ? Stream.of(RequestMethod.GET) : methodes.stream();
        return servies.flatMap(methode -> info.getPatternValues().stream().map(chemin -> methode.name() + " " + chemin));
    }

    private List<String> nonRefusees(String jeton, List<String> routes) throws Exception {
        List<String> nonRefusees = new ArrayList<>();
        for (String route : routes) {
            if (!OUVERTES_A_TOUTE_SESSION.contains(route) && statut(jeton, route) != HttpStatus.FORBIDDEN.value()) {
                nonRefusees.add(route);
            }
        }
        return nonRefusees;
    }

    private int statut(String jeton, String route) throws Exception {
        String methode = route.substring(0, route.indexOf(' '));
        String chemin = route.substring(route.indexOf(' ') + 1).replaceAll("\\{[^}]+}", UUID.randomUUID().toString());
        return mvc.perform(request(HttpMethod.valueOf(methode), chemin).header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andReturn().getResponse().getStatus();
    }
}
