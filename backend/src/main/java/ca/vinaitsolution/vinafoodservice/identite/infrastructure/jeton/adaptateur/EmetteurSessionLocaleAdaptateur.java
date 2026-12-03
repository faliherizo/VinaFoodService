package ca.vinaitsolution.vinafoodservice.identite.infrastructure.jeton.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.CleSessionLocale;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import ca.vinaitsolution.vinafoodservice.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AuthentificationSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.security.interfaces.RSAPrivateKey;
import java.time.Instant;
import java.util.List;

/**
 * Seul émetteur de jetons admis hors des profils local et test (ADR 0039, vérifié par ArchitectureTest) : RS256 avec la clé privée de
 * la plateforme, jamais un secret partagé. Le jeton ne porte que l'identité, le tenant établi ici, la méthode et la
 * génération du compte, les méthodes vérifiées ({@code amr}) et l'instant d'authentification ({@code auth_time}, reconduit au
 * renouvellement) ; les permissions restent résolues côté serveur.
 * Échéance : la plus proche de l'inactivité et de la durée absolue (celle de la plateforme, resserrée par le tenant).
 */
public class EmetteurSessionLocaleAdaptateur implements EmetteurSessionLocale {

    private final CleSessionLocale cle;
    private final JwtEncoder encodeur;
    private final Horloge horloge;

    public EmetteurSessionLocaleAdaptateur(CleSessionLocale cle, Horloge horloge) {
        this.cle = cle;
        RSAKey jwk = new RSAKey.Builder(cle.clePublique()).privateKey((RSAPrivateKey) cle.paire().getPrivate()).build();
        this.encodeur = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
        this.horloge = horloge;
    }

    @Override
    public SessionLocaleVue emettre(LocataireId locataire, SujetUtilisateur sujet, AuthentificationSession authentification,
                                    PeriodeSession periode) {
        Instant maintenant = horloge.maintenant();
        Instant expiration = periode.echeance(maintenant, cle.duree());
        JwtClaimsSet revendications = JwtClaimsSet.builder().issuer(cle.emetteur()).audience(List.of(cle.audience()))
                .subject(sujet.valeur()).issuedAt(maintenant).expiresAt(expiration)
                .claim(RevendicationsJeton.LOCATAIRE, locataire.valeur().toString())
                .claim(RevendicationsJeton.GENERATION, authentification.generation())
                .claim(RevendicationsJeton.METHODE, authentification.methode().code())
                .claim(RevendicationsJeton.METHODES_VERIFIEES, methodesVerifiees(authentification))
                .claim(RevendicationsJeton.AUTHENTIFIE_LE, periode.authentifieLe().getEpochSecond()).build();
        String jeton = encodeur.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).type("JWT").build(),
                revendications)).getTokenValue();
        return new SessionLocaleVue(jeton, expiration);
    }

    private static List<String> methodesVerifiees(AuthentificationSession authentification) {
        return authentification.avecSecondFacteur()
                ? List.of(RevendicationsJeton.AMR_MOT_DE_PASSE, RevendicationsJeton.AMR_SECOND_FACTEUR)
                : List.of(RevendicationsJeton.AMR_MOT_DE_PASSE);
    }
}
