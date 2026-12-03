package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/** Expiration obligatoire (écart E-06) : un jeton sans {@code exp} ne périmerait jamais ; sa date est contrôlée par ailleurs. */
public class ValidateurExpiration implements OAuth2TokenValidator<Jwt> {

    static final String EXPIRATION_ABSENTE = "commun.securite.expiration-absente";

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jeton) {
        return jeton.getExpiresAt() != null ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, EXPIRATION_ABSENTE, null));
    }
}
