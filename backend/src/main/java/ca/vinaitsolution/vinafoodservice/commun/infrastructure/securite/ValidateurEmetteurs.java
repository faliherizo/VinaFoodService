package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Set;

/**
 * Émetteur du jeton parmi ceux configurés (ST-14) : un même royaume peut être atteint par plusieurs origines (client de démonstration,
 * conteneur E2E), chacune donnant son propre {@code iss}. Toute autre valeur est refusée.
 */
public class ValidateurEmetteurs implements OAuth2TokenValidator<Jwt> {

    private final Set<String> emetteurs;

    public ValidateurEmetteurs(Set<String> emetteurs) {
        this.emetteurs = Set.copyOf(emetteurs);
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jeton) {
        String emetteur = jeton.getClaimAsString("iss");
        return emetteur != null && emetteurs.contains(emetteur) ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Émetteur non reconnu", null));
    }
}
