package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.doublure.PorteeRecetteContrat;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.portee.adaptateur.PorteeRecetteAdaptateur;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Portée du bottin (ADR 0101, ADR 0113) : lire, écrire et proposer sont ouverts sur tout le tenant ou au moins un site, fermés
 * sur aucun site ; approuver, qui active une version pour tous les sites, exige tout le tenant.
 */
class PorteeRecetteAdaptateurTest implements PorteeRecetteContrat {

    private static final Optional<Set<UUID>> TOUT_LE_TENANT = Optional.empty();
    private static final Optional<Set<UUID>> UN_SITE = Optional.of(Set.of(UUID.randomUUID()));
    private static final Optional<Set<UUID>> AUCUN_SITE = Optional.of(Set.of());

    static Stream<Arguments> portees() {
        return Stream.of(Arguments.of(PermissionRecette.LIRE, TOUT_LE_TENANT, true), Arguments.of(PermissionRecette.LIRE, UN_SITE, true),
                Arguments.of(PermissionRecette.PROPOSER, AUCUN_SITE, false), Arguments.of(PermissionRecette.APPROUVER, TOUT_LE_TENANT, true),
                Arguments.of(PermissionRecette.APPROUVER, UN_SITE, false), Arguments.of(PermissionRecette.APPROUVER, AUCUN_SITE, false));
    }

    @Override
    public PorteeRecette surToutLeTenant() {
        return new PorteeRecetteAdaptateur(code -> TOUT_LE_TENANT);
    }

    @Override
    public PorteeRecette sansAucunSite() {
        return new PorteeRecetteAdaptateur(code -> AUCUN_SITE);
    }

    @ParameterizedTest
    @MethodSource("portees")
    void doitOuvrirSelonLaPorteeDeLaPermissionDemandee(PermissionRecette permission, Optional<Set<UUID>> sites, boolean ouverte) {
        // Arrange
        PorteeRecetteAdaptateur portee = new PorteeRecetteAdaptateur(code -> permission.code().equals(code) ? sites : AUCUN_SITE);

        // Act
        boolean estOuverte = portee.estOuverte(permission);

        // Assert
        assertThat(estOuverte).isEqualTo(ouverte);
    }
}
