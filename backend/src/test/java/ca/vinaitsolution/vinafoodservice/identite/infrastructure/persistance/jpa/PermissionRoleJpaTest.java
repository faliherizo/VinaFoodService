package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Permission d'un rôle, élément de collection JPA : deux lignes sont la même permission si et seulement si elles ont le même tenant et
 * le même code (Hibernate compare les éléments pour savoir quoi insérer ou retirer).
 */
class PermissionRoleJpaTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final PermissionRoleJpa LIRE = new PermissionRoleJpa(TENANT, "inventaire.lire");

    static Stream<Arguments> autresLignes() {
        return Stream.of(
                Arguments.of("autre tenant", new PermissionRoleJpa(UUID.randomUUID(), "inventaire.lire")),
                Arguments.of("autre permission", new PermissionRoleJpa(TENANT, "inventaire.saisir")),
                Arguments.of("autre type", "inventaire.lire"));
    }

    @Test
    void doitTenirPourEgalesDeuxLignesDuMemeTenantEtDeLaMemePermission() {
        // Arrange
        PermissionRoleJpa meme = new PermissionRoleJpa(TENANT, "inventaire.lire");

        // Act
        boolean egales = LIRE.equals(meme);

        // Assert
        assertThat(egales).isTrue();
        assertThat(LIRE).hasSameHashCodeAs(meme);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("autresLignes")
    void doitDistinguerUneLigneDUnAutreTenantDUneAutrePermissionOuDUnAutreType(String cas, Object autre) {
        // Act
        boolean egales = LIRE.equals(autre);

        // Assert
        assertThat(egales).isFalse();
    }
}
