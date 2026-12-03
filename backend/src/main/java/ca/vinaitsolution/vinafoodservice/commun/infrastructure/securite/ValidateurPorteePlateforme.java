package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/** L'émetteur de l'éditeur n'ouvre que la console plateforme (ADR 0036) : un tenant passe par son propre fournisseur. */
public class ValidateurPorteePlateforme implements OAuth2TokenValidator<Jwt> {

    static final String PORTEE_INVALIDE = "commun.securite.portee-invalide";

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jeton) {
        return ValidateurLocataire.estPlateforme(jeton) ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, PORTEE_INVALIDE, null));
    }
}
