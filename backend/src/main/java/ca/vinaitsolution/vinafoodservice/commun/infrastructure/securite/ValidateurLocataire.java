package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

/**
 * Forme du jeton (MT-CA-4, ADR 0011) : soit un jeton de tenant (revendication {@code locataire} = UUID, sans portée), soit un
 * jeton de plateforme ({@code portee = plateforme}, sans tenant). Aucun tenant par défaut, aucun mélange des deux.
 */
public class ValidateurLocataire implements OAuth2TokenValidator<Jwt> {

    static final String LOCATAIRE_ABSENT = "commun.locataire.absent";

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jeton) {
        boolean estPlateforme = estPlateforme(jeton);
        String locataire = jeton.getClaimAsString(RevendicationsJeton.LOCATAIRE);
        boolean estValide = estPlateforme ? locataire == null : estUuid(locataire);
        return estValide ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, LOCATAIRE_ABSENT, null));
    }

    static boolean estPlateforme(Jwt jeton) {
        return RevendicationsJeton.PORTEE_PLATEFORME.equals(jeton.getClaimAsString(RevendicationsJeton.PORTEE));
    }

    static boolean estUuid(String valeur) {
        if (valeur == null) {
            return false;
        }
        try {
            return UUID.fromString(valeur).toString().equalsIgnoreCase(valeur);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
