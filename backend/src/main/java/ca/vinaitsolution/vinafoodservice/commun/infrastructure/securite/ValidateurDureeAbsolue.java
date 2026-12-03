package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Durée absolue d'une session locale (ASVS V3.3.2) : l'instant d'authentification ({@code auth_time}) est obligatoire et la session
 * est refusée au-delà de la durée absolue de la plateforme, renouvellements compris. Celle, plus stricte, du tenant est appliquée à
 * l'émission (échéance du jeton) et au renouvellement.
 */
public class ValidateurDureeAbsolue implements OAuth2TokenValidator<Jwt> {

    static final String SESSION_ECHUE = "commun.securite.session-echue";

    private final Duration dureeAbsolue;
    private final Horloge horloge;

    public ValidateurDureeAbsolue(Duration dureeAbsolue, Horloge horloge) {
        this.dureeAbsolue = Objects.requireNonNull(dureeAbsolue, "dureeAbsolue");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jeton) {
        Object valeur = jeton.getClaims().get(RevendicationsJeton.AUTHENTIFIE_LE);
        Instant authentifieLe = valeur instanceof Number secondes ? Instant.ofEpochSecond(secondes.longValue())
                : valeur instanceof Instant instant ? instant : null;
        boolean estValide = authentifieLe != null && horloge.maintenant().isBefore(authentifieLe.plus(dureeAbsolue));
        return estValide ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, SESSION_ECHUE, null));
    }
}
