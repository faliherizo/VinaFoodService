package ca.vinaitsolution.vinafoodservice.commun.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RattachementIdentite;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes.ProprietesFournisseurOidc;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.AccesReseauFournisseur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ChaineDecodage;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.DecodeurFournisseurs;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.DecodeurParEmetteur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.DecodeurSujet;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ValidateurAudience;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ValidateurEmetteurs;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ValidateurExpiration;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ValidateurLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ValidateurSujet;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.nio.charset.StandardCharsets;

/**
 * Jetons signés HS256 par un secret partagé : développement local et tests seulement (ArchitectureTest l'impose) ; s'y ajoutent ceux du
 * fournisseur de chaque tenant, comme en production (MT-12 a), et, si un royaume est configuré, ceux du fournisseur de démonstration
 * (ST-14). Le réseau interne n'y est admis que pour le bac à sable local.
 */
@Configuration
@Profile({"local", "test"})
public class ConfigurationJetonDeveloppement {

    static final String AUDIENCE = "vinafood-api";

    /** Ce dont dépend le rattachement d'un jeton à un tenant, et la fin commune de la chaîne (sessions locales, tenant actif). */
    record Tenants(FournisseursIdentite fournisseurs, RattachementIdentite rattachement, ChaineDecodage chaine) {
    }

    @Bean
    Tenants tenants(FournisseursIdentite fournisseurs, RattachementIdentite rattachement, ChaineDecodage chaine) {
        return new Tenants(fournisseurs, rattachement, chaine);
    }

    @Bean
    JwtDecoder decodeurJeton(@Value("${vinafood.securite.jeton.secret-developpement}") String secret,
                             @Value("${vinafood.securite.fournisseurs.reseau-interne-admis:false}") boolean reseauInterne,
                             ProprietesFournisseurOidc royaume, Tenants tenants) {
        JwtDecoder demonstration = demonstration(secret);
        JwtDecoder defaut = royaume.estConfigure()
                ? new DecodeurParEmetteur(royaume.ensembleEmetteurs(), royaume(royaume), demonstration) : demonstration;
        return tenants.chaine().completer(new DecodeurFournisseurs(tenants.fournisseurs(), tenants.rattachement(),
                new AccesReseauFournisseur(reseauInterne), defaut));
    }

    private static JwtDecoder demonstration(String secret) {
        NimbusJwtDecoder decodeur = NimbusJwtDecoder
                .withSecretKey(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .build();
        decodeur.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefault(), new ValidateurExpiration(),
                ValidateurAudience.siPresente(AUDIENCE), new ValidateurSujet(DecodeurSujet.SUB), new ValidateurLocataire()));
        return sansIdentiteExterne(decodeur);
    }

    /** Seul {@link DecodeurFournisseurs} établit une identité externe : celle qu'un jeton de démonstration annoncerait est refusée. */
    private static JwtDecoder sansIdentiteExterne(JwtDecoder decodeur) {
        return jeton -> {
            Jwt decode = decodeur.decode(jeton);
            if (decode.hasClaim(RevendicationsJeton.SUJET_EXTERNE)) {
                throw new BadJwtException("Identité externe non vérifiée");
            }
            return decode;
        };
    }

    /** ST-14 : jetons du royaume de démonstration (Keycloak), clés publiées, émetteurs listés, sujet de la revendication configurée. */
    private static JwtDecoder royaume(ProprietesFournisseurOidc fournisseur) {
        NimbusJwtDecoder decodeur = NimbusJwtDecoder.withJwkSetUri(fournisseur.clesPubliques()).build();
        decodeur.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefault(), new ValidateurExpiration(),
                new ValidateurEmetteurs(fournisseur.ensembleEmetteurs()), new ValidateurSujet(fournisseur.revendicationSujet()),
                new ValidateurLocataire()));
        return sansIdentiteExterne(new DecodeurSujet(decodeur, fournisseur.revendicationSujet()));
    }
}
