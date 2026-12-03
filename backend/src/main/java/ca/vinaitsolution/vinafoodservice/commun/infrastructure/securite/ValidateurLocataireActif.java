package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

/**
 * Tenant inscrit et actif, vérifié à chaque requête sans cache (MT-01, ADR 0011) : une suspension prend effet à la requête
 * suivante sur toutes les instances. Un jeton de forme invalide est laissé à {@link ValidateurLocataire} (déjà refusé).
 */
public class ValidateurLocataireActif implements OAuth2TokenValidator<Jwt> {

    static final String LOCATAIRE_INACTIF = "commun.locataire.inactif";

    private final RegistreLocataires registre;

    public ValidateurLocataireActif(RegistreLocataires registre) {
        this.registre = registre;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jeton) {
        String locataire = jeton.getClaimAsString(RevendicationsJeton.LOCATAIRE);
        boolean estServi = ValidateurLocataire.estPlateforme(jeton) || !ValidateurLocataire.estUuid(locataire)
                || registre.estActif(new LocataireId(UUID.fromString(locataire)));
        return estServi ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, LOCATAIRE_INACTIF, null));
    }
}
