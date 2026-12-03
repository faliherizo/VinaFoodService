package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.RegistreLocatairesFixe;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** MT-01, CA-3 et CA-4 : seul un tenant inscrit et actif est servi ; le contrôle n'interroge le registre que pour lui. */
class ValidateurLocataireActifTest {

    private static final UUID ACTIF = UUID.fromString("0f3c2b1a-0000-4000-8000-00000000d3a0");
    private final ValidateurLocataireActif validateur = new ValidateurLocataireActif(
            new RegistreLocatairesFixe(Set.of(new LocataireId(ACTIF))));

    @Test
    void doitServirUnTenantActif() {
        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(jeton("locataire", ACTIF.toString()));

        // Assert
        assertThat(resultat.hasErrors()).isFalse();
    }

    @Test
    void doitRefuserUnTenantInconnuOuSuspendu() {
        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(jeton("locataire", UUID.randomUUID().toString()));

        // Assert
        assertThat(resultat.getErrors()).extracting(erreur -> erreur.getDescription())
                .containsExactly(ValidateurLocataireActif.LOCATAIRE_INACTIF);
    }

    @Test
    void doitLaisserPasserUnJetonDePlateforme() {
        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(jeton("portee", "plateforme"));

        // Assert
        assertThat(resultat.hasErrors()).isFalse();
    }

    @Test
    void doitLaisserAuValidateurDeFormeUnTenantMalForme() {
        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(jeton("locataire", "pas-un-uuid"));

        // Assert
        assertThat(resultat.hasErrors()).isFalse();
    }

    private static Jwt jeton(String revendication, String valeur) {
        return Jwt.withTokenValue("jeton").header("alg", "HS256").subject("sujet").claim(revendication, valeur)
                .issuedAt(Instant.EPOCH).expiresAt(Instant.EPOCH.plusSeconds(60)).build();
    }
}
