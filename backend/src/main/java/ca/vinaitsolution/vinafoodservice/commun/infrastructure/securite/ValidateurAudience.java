package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

/** Audience (écart E-05) : un jeton émis pour une autre application n'ouvre pas celle-ci, même signé par un fournisseur accepté. */
public final class ValidateurAudience implements OAuth2TokenValidator<Jwt> {

    static final String AUDIENCE_INVALIDE = "commun.securite.audience-invalide";

    private final String attendue;
    private final boolean estObligatoire;

    private ValidateurAudience(String attendue, boolean estObligatoire) {
        if (attendue == null || attendue.isBlank()) {
            throw new IllegalArgumentException("Audience attendue absente");
        }
        this.attendue = attendue;
        this.estObligatoire = estObligatoire;
    }

    /** Le jeton doit porter cette audience. */
    public static ValidateurAudience obligatoire(String attendue) {
        return new ValidateurAudience(attendue, true);
    }

    /** Jetons de développement : l'audience peut manquer, mais jamais désigner une autre application. */
    public static ValidateurAudience siPresente(String attendue) {
        return new ValidateurAudience(attendue, false);
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jeton) {
        List<String> audiences = jeton.getAudience();
        boolean estAbsente = audiences == null || audiences.isEmpty();
        boolean estAdmise = estAbsente ? !estObligatoire : audiences.contains(attendue);
        return estAdmise ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, AUDIENCE_INVALIDE, null));
    }
}
