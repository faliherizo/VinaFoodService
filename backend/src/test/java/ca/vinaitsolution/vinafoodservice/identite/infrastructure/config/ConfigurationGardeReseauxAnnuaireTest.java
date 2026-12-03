package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.env.MockEnvironment;

import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * VM-06b, ADR 0058 : hors des profils local et test, aucun réseau d'annuaire ne recouvre la boucle locale, les métadonnées de
 * l'hébergeur ni le réseau de la plateforme, qui doit être déclaré dès qu'un réseau d'annuaire l'est.
 */
class ConfigurationGardeReseauxAnnuaireTest {

    private static final String VPC = "10.40.0.0/16";

    /** Environnement de ces profils et propriétés ; une valeur absente du tableau vaut une chaîne vide. */
    private static MockEnvironment environnement(String profils, String permis, String plateforme) {
        MockEnvironment environnement = new MockEnvironment()
                .withProperty(ConfigurationGardeReseauxAnnuaire.PERMIS, Objects.requireNonNullElse(permis, ""))
                .withProperty(ConfigurationGardeReseauxAnnuaire.PLATEFORME, Objects.requireNonNullElse(plateforme, ""));
        String actifs = Objects.requireNonNullElse(profils, "");
        environnement.setActiveProfiles(actifs.isBlank() ? new String[0] : actifs.split(" "));
        return environnement;
    }

    @ParameterizedTest(name = "« {0} » refusé")
    @CsvSource(delimiter = '|', value = {"127.0.0.0/8", "127.0.0.1/32", "::1/128", "169.254.169.254/32", "169.254.0.0/16",
        "fd00:ec2::254/128", "10.40.3.0/24", "10.0.0.0/8", "'10.20.0.0/24, 10.40.0.0/16'"})
    void doitRefuserUnReseauDAnnuaireQuiRecouvreLaPlateforme(String permis) {
        // Arrange
        MockEnvironment production = environnement("", permis, VPC);

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> ConfigurationGardeReseauxAnnuaire.verifier(production)).withMessageContaining("refusé");
    }

    @ParameterizedTest(name = "« {0} » sans réseau de la plateforme")
    @CsvSource({"10.20.0.0/24", "'10.20.0.0/24,10.30.1.0/28'"})
    void doitExigerLeReseauDeLaPlateformeDesQuUnReseauDAnnuaireEstDeclare(String permis) {
        // Arrange
        MockEnvironment production = environnement("", permis, " ");

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> ConfigurationGardeReseauxAnnuaire.verifier(production))
                .withMessageContaining(ConfigurationGardeReseauxAnnuaire.PLATEFORME);
    }

    @ParameterizedTest(name = "profils « {0} », permis « {1} », plateforme « {2} »")
    @CsvSource(delimiter = '|', value = {"|10.20.0.0/24, 10.30.1.0/28|10.40.0.0/16", "||", "| , |", "local|127.0.0.0/8|",
        "test|127.0.0.0/8,::1/128|", "|2001:db8::/32|10.40.0.0/16"})
    void doitAdmettreLesReseauxDesEtablissementsOuLeDeveloppement(String profils, String permis, String plateforme) {
        // Arrange
        MockEnvironment environnement = environnement(profils, permis, plateforme);

        // Act & Assert
        assertThatNoException().isThrownBy(() -> ConfigurationGardeReseauxAnnuaire.verifier(environnement));
    }
}
