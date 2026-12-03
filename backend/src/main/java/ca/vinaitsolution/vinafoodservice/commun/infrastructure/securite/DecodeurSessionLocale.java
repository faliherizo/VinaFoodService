package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.CleSessionLocale;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Jeton d'une session ouverte par compte local (ADR 0039) : signature RS256 de la plateforme, émetteur, audience, expiration, sujet,
 * tenant, génération en vigueur du compte et durée absolue depuis l'authentification ({@code auth_time}). Le jeton rendu ne garde
 * que ces revendications ; une identité externe ou une portée qu'il annoncerait est refusée. Les permissions restent résolues côté
 * serveur (ConvertisseurJeton). Expiration et durée absolue se lisent sur l'{@link Horloge} injectée (normes §3.2).
 */
public class DecodeurSessionLocale implements JwtDecoder {

    private final NimbusJwtDecoder decodeur;
    private final String emetteur;

    public DecodeurSessionLocale(CleSessionLocale cle, SessionsLocales sessions, Horloge horloge) {
        this.emetteur = cle.emetteur();
        this.decodeur = NimbusJwtDecoder.withPublicKey(cle.clePublique()).signatureAlgorithm(SignatureAlgorithm.RS256).build();
        JwtTimestampValidator horodatage = new JwtTimestampValidator();
        horodatage.setClock(new HorlogeDuJeton(horloge));
        decodeur.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithValidators(List.of(horodatage, new JwtIssuerValidator(emetteur))),
                new ValidateurExpiration(), ValidateurAudience.obligatoire(cle.audience()), new ValidateurSujet(DecodeurSujet.SUB),
                new ValidateurLocataire(), new ValidateurGenerationSessionLocale(sessions),
                new ValidateurDureeAbsolue(cle.duree(), horloge)));
    }

    /** {@link Clock} attendue par le validateur d'horodatage de Spring Security, lue sur l'horloge de l'application. */
    static final class HorlogeDuJeton extends Clock {

        private final Horloge horloge;
        private final ZoneId zone;

        HorlogeDuJeton(Horloge horloge) {
            this(horloge, ZoneOffset.UTC);
        }

        private HorlogeDuJeton(Horloge horloge, ZoneId zone) {
            this.horloge = horloge;
            this.zone = zone;
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId autreZone) {
            return new HorlogeDuJeton(horloge, autreZone);
        }

        @Override
        public Instant instant() {
            return horloge.maintenant();
        }
    }

    /** Émetteur des sessions locales : sert à aiguiller le jeton vers ce décodeur. */
    public String emetteur() {
        return emetteur;
    }

    @Override
    public Jwt decode(String jeton) {
        Jwt verifie = decodeur.decode(jeton);
        if (verifie.hasClaim(RevendicationsJeton.SUJET_EXTERNE) || verifie.hasClaim(RevendicationsJeton.PORTEE)
                || verifie.hasClaim(RevendicationsJeton.PERMISSIONS)) {
            throw new BadJwtException("Revendication étrangère à une session locale");
        }
        return verifie;
    }
}
