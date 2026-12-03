package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Révocation des sessions locales (ADR 0039, VM-02 CA-7) : la génération portée par le jeton doit être celle du compte ; changer le
 * mot de passe l'incrémente et ferme toutes les sessions ouvertes avant. Revendication absente ou tenant illisible : refus.
 */
public class ValidateurGenerationSessionLocale implements OAuth2TokenValidator<Jwt> {

    static final String SESSION_REVOQUEE = "commun.securite.session-revoquee";
    /** Jeton émis avant la revendication {@code methode} (ADR 0045) : session par compte local. */
    static final String METHODE_PAR_DEFAUT = "locale";

    private final SessionsLocales sessions;

    public ValidateurGenerationSessionLocale(SessionsLocales sessions) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jeton) {
        Object generation = jeton.getClaims().get(RevendicationsJeton.GENERATION);
        String locataire = jeton.getClaimAsString(RevendicationsJeton.LOCATAIRE);
        String methode = Optional.ofNullable(jeton.getClaimAsString(RevendicationsJeton.METHODE)).orElse(METHODE_PAR_DEFAUT);
        boolean estEnVigueur = generation instanceof Number nombre && ValidateurLocataire.estUuid(locataire)
                && sessions.estEnVigueur(new LocataireId(UUID.fromString(locataire)), jeton.getSubject(), methode, nombre.intValue());
        return estEnVigueur ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, SESSION_REVOQUEE, null));
    }
}
