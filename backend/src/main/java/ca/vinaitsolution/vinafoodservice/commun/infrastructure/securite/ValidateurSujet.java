package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Sujet obligatoire (tests de pénétration, 22 novembre 2026) : un jeton bien signé mais sans sujet n'authentifie personne ; il est refusé
 * (401) au lieu d'ouvrir une session anonyme que seule l'absence de rôle arrêterait (403). La revendication vérifiée est celle qui porte
 * le sujet ({@code sub}, ou celle du fournisseur d'identité, ST-14). Son format est celui d'un sujet inscrit (écart E-04) : un caractère
 * de contrôle finissait en erreur 500.
 */
public class ValidateurSujet implements OAuth2TokenValidator<Jwt> {

    static final String SUJET_ABSENT = "commun.securite.sujet-absent";

    private static final Pattern FORMAT = Pattern.compile("[!-~]{1,200}");

    private final String revendication;

    public ValidateurSujet(String revendication) {
        this.revendication = Objects.requireNonNull(revendication, "revendication");
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jeton) {
        String sujet = jeton.getClaimAsString(revendication);
        return sujet != null && FORMAT.matcher(sujet).matches() ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, SUJET_ABSENT, null));
    }
}
