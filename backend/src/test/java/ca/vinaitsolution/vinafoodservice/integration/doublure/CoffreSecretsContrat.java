package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ValeurSecrete;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VersionsSecret;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat du port {@link CoffreSecrets} (VF-61, ADR 0188), exécuté contre chaque coffre (LSP) : version courante seule ou avec la
 * précédente, nom inconnu ou secret vide introuvables, tenants isolés. Un coffre distant s'éprouve en plus par
 * {@link CoffreSecretsDistantContrat}. Secrets FICTIFS.
 */
public interface CoffreSecretsContrat {

    LocataireId TENANT = new LocataireId(UUID.fromString("0f61c0ff-0000-4000-8000-000000000061"));
    LocataireId AUTRE_TENANT = new LocataireId(UUID.fromString("0f61c0ff-0000-4000-8000-000000000062"));

    /** Secret déposé au coffre : version courante (vide possible) et précédente éventuelle. */
    record Depot(LocataireId locataire, String reference, String courante, Optional<String> precedente) {
    }

    /** Coffre qui contient exactement ces dépôts. */
    CoffreSecrets coffre(List<Depot> depots);

    private CoffreSecrets depose() {
        return coffre(List.of(new Depot(TENANT, "seul", "secret-seul", Optional.empty()),
                new Depot(TENANT, "en-rotation", "secret-nouveau", Optional.of("secret-ancien")),
                new Depot(TENANT, "vide", "", Optional.empty()),
                new Depot(AUTRE_TENANT, "du-voisin", "secret-du-voisin", Optional.empty())));
    }

    @Test
    default void doitRendreLaVersionCouranteSeule() {
        // Act
        VersionsSecret versions = depose().lire(TENANT, new ReferenceSecret("seul"));

        // Assert
        assertThat(versions).isEqualTo(VersionsSecret.seule(new ValeurSecrete("secret-seul")));
    }

    @Test
    default void doitRendreLaVersionPrecedentePendantLaRotation() {
        // Act
        VersionsSecret versions = depose().lire(TENANT, new ReferenceSecret("en-rotation"));

        // Assert
        assertThat(versions).isEqualTo(new VersionsSecret(new ValeurSecrete("secret-nouveau"), Optional.of(new ValeurSecrete("secret-ancien"))));
    }

    @Test
    default void doitTenirPourIntrouvableUnNomInconnu() {
        // Arrange
        CoffreSecrets coffre = depose();

        // Act & Assert
        assertThatExceptionOfType(SecretIntrouvable.class).isThrownBy(() -> coffre.lire(TENANT, new ReferenceSecret("inconnu")));
    }

    @Test
    default void doitTenirPourIntrouvableUnSecretVide() {
        // Arrange
        CoffreSecrets coffre = depose();

        // Act & Assert
        assertThatExceptionOfType(SecretIntrouvable.class).isThrownBy(() -> coffre.lire(TENANT, new ReferenceSecret("vide")));
    }

    @Test
    default void doitTaireLeSecretDUnAutreTenant() {
        // Arrange
        CoffreSecrets coffre = depose();

        // Act & Assert
        assertThatExceptionOfType(SecretIntrouvable.class).isThrownBy(() -> coffre.lire(TENANT, new ReferenceSecret("du-voisin")));
    }

    @Test
    default void doitTaireAUnAutreTenantLeSecretDuTenant() {
        // Arrange
        CoffreSecrets coffre = depose();

        // Act & Assert
        assertThatExceptionOfType(SecretIntrouvable.class).isThrownBy(() -> coffre.lire(AUTRE_TENANT, new ReferenceSecret("seul")));
    }
}
